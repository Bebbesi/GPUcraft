package com.oalgocraft.gpucraft.passive;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.DataFormatException;
import java.util.zip.GZIPInputStream;
import java.util.zip.Inflater;

/**
 * Lock-free-friendly, memory-bounded Anvil {@code .mca} region bitmap index that distinguishes
 * genuinely generated {@code minecraft:full} chunks from border proto-chunks ({@code empty},
 * {@code structure_starts}, {@code noise}, {@code features}).
 *
 * <p>Reads the 4 KB Anvil location header first (empty entries cost zero extra I/O), and for
 * non-empty entries inspects the chunk's compressed NBT {@code Status}/{@code status} tag on
 * the background {@code gpucraft-region-scanner} daemon thread — never on the server tick thread!
 */
public final class RegionBitmapIndex {
    public static final int MAX_CACHED_REGIONS = 1024;
    private static final int ANVIL_HEADER_BYTES = 4096;
    private static final int MAX_CHUNK_COMPRESSED_BYTES = 4 * 1024 * 1024;
    private static final int INFLATE_BUF_SIZE = 8192;
    private static final int WINDOW_OVERLAP = 48;

    private static final byte[] STATUS_FULL_NS = "minecraft:full".getBytes(StandardCharsets.UTF_8);
    private static final byte[] STATUS_FULL_SHORT = "full".getBytes(StandardCharsets.UTF_8);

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
     * Checks whether chunk {@code (cx, cz)} already exists as {@code minecraft:full} on disk
     * (or has been marked generated in memory). Proto-chunks return {@code false}.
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

        BitSet loaded = readAnvilFullChunkBitmap(regionDir, rx, rz);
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
     * Marks a newly generated {@code FULL} chunk present immediately so it is never re-queued
     * before {@code IOWorker} flushes the {@code .mca} file to disk.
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
     * Scans all {@code r.*.*.mca} files in {@code regionDir}, counting ONLY chunks whose NBT
     * {@code Status} is {@code minecraft:full} (never border proto-chunks!).
     */
    public RegionDirScan scanRegionDirectory(String dimensionId, Path regionDir) {
        if (regionDir == null || !Files.isDirectory(regionDir)) {
            return new RegionDirScan(0, 0L);
        }
        int regionFiles = 0;
        long existingChunks = 0L;
        ByteBuffer headerBuf = ByteBuffer.allocate(ANVIL_HEADER_BYTES).order(ByteOrder.BIG_ENDIAN);
        byte[] inflateBuf = new byte[WINDOW_OVERLAP + INFLATE_BUF_SIZE];

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(regionDir, "r.*.*.mca")) {
            for (Path path : stream) {
                if (!Files.isRegularFile(path)) {
                    continue;
                }
                regionFiles++;
                BitSet bits = readRegionFullChunks(path, headerBuf, inflateBuf);
                existingChunks += bits.cardinality();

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

    private BitSet readAnvilFullChunkBitmap(Path regionDir, int rx, int rz) {
        if (regionDir == null) {
            return new BitSet(1024);
        }
        Path mca = regionDir.resolve("r." + rx + "." + rz + ".mca");
        if (!Files.isRegularFile(mca)) {
            return new BitSet(1024);
        }
        ByteBuffer headerBuf = ByteBuffer.allocate(ANVIL_HEADER_BYTES).order(ByteOrder.BIG_ENDIAN);
        byte[] inflateBuf = new byte[WINDOW_OVERLAP + INFLATE_BUF_SIZE];
        return readRegionFullChunks(mca, headerBuf, inflateBuf);
    }

    private BitSet readRegionFullChunks(Path mca, ByteBuffer headerBuf, byte[] inflateBuf) {
        BitSet bits = new BitSet(1024);
        headerBuf.clear();
        try (FileChannel ch = FileChannel.open(mca, StandardOpenOption.READ)) {
            long fileSize = ch.size();
            if (fileSize < ANVIL_HEADER_BYTES) {
                return bits;
            }
            if (!readFully(ch, headerBuf, 0L)) {
                return bits;
            }
            diskHeaderReads.incrementAndGet();

            ByteBuffer chunkHdr = ByteBuffer.allocate(5).order(ByteOrder.BIG_ENDIAN);
            for (int i = 0; i < 1024; i++) {
                int loc = headerBuf.getInt(i * 4);
                if (loc == 0) {
                    continue;
                }
                int sectorOffset = (loc >>> 8) & 0xFFFFFF;
                int sectorCount = loc & 0xFF;
                if (sectorOffset < 2 || sectorCount <= 0) {
                    continue;
                }
                long byteOffset = (long) sectorOffset * 4096L;
                if (byteOffset + 5L > fileSize) {
                    continue;
                }
                chunkHdr.clear();
                if (!readFully(ch, chunkHdr, byteOffset)) {
                    continue;
                }
                int payloadLen = chunkHdr.getInt(0);
                int compressionType = chunkHdr.get(4) & 0xFF;
                int dataLen = payloadLen - 1;
                if (dataLen <= 0 || dataLen > MAX_CHUNK_COMPRESSED_BYTES || byteOffset + 5L + dataLen > fileSize) {
                    continue;
                }

                // External chunk file flag (bit 7 set -> compressionType >= 128) is rare; skip safely
                if ((compressionType & 0x80) != 0) {
                    continue;
                }

                byte[] compressed = new byte[dataLen];
                ByteBuffer dataBuf = ByteBuffer.wrap(compressed);
                if (!readFully(ch, dataBuf, byteOffset + 5L)) {
                    continue;
                }

                if (isCompressedChunkStatusFull(compressed, compressionType, inflateBuf)) {
                    bits.set(i);
                }
            }
        } catch (IOException ignored) {
        }
        return bits;
    }

    private static boolean readFully(FileChannel ch, ByteBuffer dst, long position) throws IOException {
        long pos = position;
        while (dst.hasRemaining()) {
            int r = ch.read(dst, pos);
            if (r < 0) {
                return false;
            }
            pos += r;
        }
        dst.flip();
        return true;
    }

    /**
     * Streams decompressed NBT bytes looking for {@code TAG_String "Status"|"status"} and returns
     * {@code true} ONLY if its value is {@code "minecraft:full"} or {@code "full"}.
     */
    static boolean isCompressedChunkStatusFull(byte[] data, int compressionType, byte[] workBuf) {
        if (compressionType == 3) {
            return scanStatusTagInWindow(data, 0, data.length) == 1;
        }
        if (compressionType == 2) {
            Inflater inflater = new Inflater();
            try {
                inflater.setInput(data);
                int carry = 0;
                while (!inflater.finished() && !inflater.needsInput()) {
                    int n = inflater.inflate(workBuf, carry, INFLATE_BUF_SIZE);
                    if (n <= 0) {
                        if (inflater.needsDictionary()) break;
                        break;
                    }
                    int total = carry + n;
                    int verdict = scanStatusTagInWindow(workBuf, 0, total);
                    if (verdict != 0) {
                        return verdict > 0;
                    }
                    carry = Math.min(WINDOW_OVERLAP, total);
                    System.arraycopy(workBuf, total - carry, workBuf, 0, carry);
                }
            } catch (DataFormatException ignored) {
            } finally {
                inflater.end();
            }
            return false;
        }
        if (compressionType == 1) {
            try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(data))) {
                int carry = 0;
                int n;
                while ((n = gis.read(workBuf, carry, INFLATE_BUF_SIZE)) > 0) {
                    int total = carry + n;
                    int verdict = scanStatusTagInWindow(workBuf, 0, total);
                    if (verdict != 0) {
                        return verdict > 0;
                    }
                    carry = Math.min(WINDOW_OVERLAP, total);
                    System.arraycopy(workBuf, total - carry, workBuf, 0, carry);
                }
            } catch (IOException ignored) {
            }
            return false;
        }
        return false;
    }

    /**
     * Scans {@code buf[off..off+len)} for an NBT {@code TAG_String} named {@code Status} or {@code status}:
     * {@code [0x08, 0x00, 0x06, 'S'|'s', 't', 'a', 't', 'u', 's', hiLen, loLen, valueBytes...]}.
     *
     * @return {@code 1} if {@code minecraft:full}/{@code full}, {@code -1} if another status (proto-chunk),
     *         {@code 0} if not yet seen in this buffer window.
     */
    static int scanStatusTagInWindow(byte[] buf, int off, int len) {
        int end = off + len;
        int limit = end - 11; // 1(tag) + 2(nameLen) + 6("Status") + 2(valLen) = 11 header bytes
        for (int i = off; i <= limit; i++) {
            if (buf[i] == 0x08
                    && buf[i + 1] == 0x00
                    && buf[i + 2] == 0x06
                    && (buf[i + 3] == 'S' || buf[i + 3] == 's')
                    && buf[i + 4] == 't'
                    && buf[i + 5] == 'a'
                    && buf[i + 6] == 't'
                    && buf[i + 7] == 'u'
                    && buf[i + 8] == 's') {
                int valLen = ((buf[i + 9] & 0xFF) << 8) | (buf[i + 10] & 0xFF);
                int valStart = i + 11;
                if (valLen <= 0 || valLen > 64) {
                    continue;
                }
                if (valStart + valLen > end) {
                    // Spans into next inflate window — let overlap catch it on next iteration
                    return 0;
                }
                if (matchesBytes(buf, valStart, valLen, STATUS_FULL_NS)
                        || matchesBytes(buf, valStart, valLen, STATUS_FULL_SHORT)) {
                    return 1;
                }
                return -1;
            }
        }
        return 0;
    }

    private static boolean matchesBytes(byte[] buf, int off, int len, byte[] expected) {
        if (len != expected.length) {
            return false;
        }
        for (int i = 0; i < len; i++) {
            if (buf[off + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }

    /** Matches vanilla {@code RegionFile#getOffsetIndex(ChunkPos)}: {@code (cx & 31) + (cz & 31) * 32}. */
    public static int chunkBitIndex(int cx, int cz) {
        return (cx & 31) + ((cz & 31) << 5);
    }
}
