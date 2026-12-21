package com.oalgocraft.gpucraft.passive;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lock-free-friendly, memory-bounded Anvil {@code .mca} region header bitmap index.
 *
 * <p>Reads ONLY the first 4,096 bytes of {@code r.<rx>.<rz>.mca} (1,024 big-endian {@code int}
 * location table entries; non-zero = chunk exists on disk) into a compact 128-byte {@link BitSet}.
 * Bounded to {@link #MAX_CACHED_REGIONS} LRU entries (~128 KB RAM total).
 *
 * <p>Must ONLY perform disk reads on background daemon I/O threads — never on the server tick thread!
 */
public final class RegionBitmapIndex {
    public static final int MAX_CACHED_REGIONS = 1024;
    private static final int ANVIL_HEADER_BYTES = 4096;

    public record RegionKey(String dimensionId, int regionX, int regionZ) {}

    public record RegionDirScan(int regionFileCount, long existingChunkCount) {}

    private final Map<RegionKey, BitSet> lruCache;
    private final AtomicLong diskHeaderReads = new AtomicLong();
    private final AtomicLong cacheHits = new AtomicLong();

    public RegionBitmapIndex() {
        this(MAX_CACHED_REGIONS);
    }

    public RegionBitmapIndex(int maxCachedRegions) {
        int cap = Math.max(16, maxCachedRegions);
        this.lruCache = new LinkedHashMap<>(Math.min(cap, 256), 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<RegionKey, BitSet> eldest) {
                return size() > cap;
            }
        };
    }

    /**
     * Checks whether chunk {@code (cx, cz)} already exists in its {@code .mca} Anvil header
     * (or has been marked generated in memory).
     */
    public boolean hasChunkOnDisk(String dimensionId, Path regionDir, int cx, int cz) {
        int rx = cx >> 5;
        int rz = cz >> 5;
        int bitIdx = chunkBitIndex(cx, cz);
        RegionKey key = new RegionKey(dimensionId, rx, rz);

        BitSet bits;
        synchronized (lruCache) {
            bits = lruCache.get(key);
        }
        if (bits != null) {
            cacheHits.incrementAndGet();
            synchronized (bits) {
                return bits.get(bitIdx);
            }
        }

        BitSet loaded = readAnvilHeaderBitmap(regionDir, rx, rz);
        synchronized (lruCache) {
            BitSet existing = lruCache.get(key);
            if (existing != null) {
                synchronized (existing) {
                    existing.or(loaded);
                    return existing.get(bitIdx);
                }
            }
            lruCache.put(key, loaded);
        }
        synchronized (loaded) {
            return loaded.get(bitIdx);
        }
    }

    /**
     * Marks a newly generated chunk present immediately so it is never re-queued before
     * {@code IOWorker} flushes the {@code .mca} file header to disk.
     */
    public void markGenerated(String dimensionId, int cx, int cz) {
        int rx = cx >> 5;
        int rz = cz >> 5;
        int bitIdx = chunkBitIndex(cx, cz);
        RegionKey key = new RegionKey(dimensionId, rx, rz);

        synchronized (lruCache) {
            BitSet bits = lruCache.get(key);
            if (bits != null) {
                synchronized (bits) {
                    bits.set(bitIdx);
                }
            }
        }
    }

    public void invalidateRegion(String dimensionId, int rx, int rz) {
        synchronized (lruCache) {
            lruCache.remove(new RegionKey(dimensionId, rx, rz));
        }
    }

    public void invalidateDimension(String dimensionId) {
        synchronized (lruCache) {
            lruCache.keySet().removeIf(k -> k.dimensionId().equals(dimensionId));
        }
    }

    public void clear() {
        synchronized (lruCache) {
            lruCache.clear();
        }
    }

    public int cachedRegionCount() {
        synchronized (lruCache) {
            return lruCache.size();
        }
    }

    public long diskHeaderReads() {
        return diskHeaderReads.get();
    }

    public long cacheHits() {
        return cacheHits.get();
    }

    /**
     * Scans all {@code r.*.*.mca} files in {@code regionDir} by reading only each file's 4 KB header.
     */
    public RegionDirScan scanRegionDirectory(String dimensionId, Path regionDir) {
        if (regionDir == null || !Files.isDirectory(regionDir)) {
            return new RegionDirScan(0, 0L);
        }
        int regionFiles = 0;
        long existingChunks = 0L;
        ByteBuffer buf = ByteBuffer.allocate(ANVIL_HEADER_BYTES).order(ByteOrder.BIG_ENDIAN);

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(regionDir, "r.*.*.mca")) {
            for (Path path : stream) {
                if (!Files.isRegularFile(path)) {
                    continue;
                }
                regionFiles++;
                BitSet bits = readHeaderIntoBitSet(path, buf);
                existingChunks += bits.cardinality();

                // Opportunistically warm LRU cache if filename parses cleanly
                String name = path.getFileName().toString();
                String[] parts = name.split("\\.");
                if (parts.length == 4) {
                    try {
                        int rx = Integer.parseInt(parts[1]);
                        int rz = Integer.parseInt(parts[2]);
                        RegionKey key = new RegionKey(dimensionId, rx, rz);
                        synchronized (lruCache) {
                            BitSet prev = lruCache.get(key);
                            if (prev != null) {
                                synchronized (prev) {
                                    prev.or(bits);
                                }
                            } else {
                                lruCache.put(key, bits);
                            }
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (IOException ignored) {
        }
        return new RegionDirScan(regionFiles, existingChunks);
    }

    private BitSet readAnvilHeaderBitmap(Path regionDir, int rx, int rz) {
        if (regionDir == null) {
            return new BitSet(1024);
        }
        Path mca = regionDir.resolve("r." + rx + "." + rz + ".mca");
        if (!Files.isRegularFile(mca)) {
            return new BitSet(1024);
        }
        ByteBuffer buf = ByteBuffer.allocate(ANVIL_HEADER_BYTES).order(ByteOrder.BIG_ENDIAN);
        return readHeaderIntoBitSet(mca, buf);
    }

    private BitSet readHeaderIntoBitSet(Path mca, ByteBuffer buf) {
        BitSet bits = new BitSet(1024);
        buf.clear();
        try (FileChannel ch = FileChannel.open(mca, StandardOpenOption.READ)) {
            if (ch.size() < ANVIL_HEADER_BYTES) {
                return bits;
            }
            int read = 0;
            while (read < ANVIL_HEADER_BYTES) {
                int r = ch.read(buf);
                if (r < 0) break;
                read += r;
            }
            diskHeaderReads.incrementAndGet();
            if (read < ANVIL_HEADER_BYTES) {
                return bits;
            }
            buf.flip();
            for (int i = 0; i < 1024; i++) {
                if (buf.getInt(i * 4) != 0) {
                    bits.set(i);
                }
            }
        } catch (IOException ignored) {
        }
        return bits;
    }

    /** Matches vanilla {@code RegionFile#getOffsetIndex(ChunkPos)}: {@code (cx & 31) + (cz & 31) * 32}. */
    public static int chunkBitIndex(int cx, int cz) {
        return (cx & 31) + ((cz & 31) << 5);
    }
}
