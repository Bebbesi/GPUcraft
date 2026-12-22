package com.oalgocraft.gpucraft.passive;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

/**
 * Lock-free-friendly, memory-bounded Anvil {@code .mca} region bitmap index that distinguishes
 * genuinely generated {@code minecraft:full} chunks from border proto-chunks ({@code empty},
 * {@code structure_starts}, {@code noise}, {@code features}).
 *
 * <p>Caches per-file {@code (size, lastModifiedTime)} stamps so periodic directory rescans skip
 * unchanged {@code .mca} files with zero I/O or heap allocation, and reuses thread-local scratch
 * buffers when reading modified region files.
 */
public final class RegionBitmapIndex {
    public static final int MAX_CACHED_REGIONS = 1024;
    private static final int ANVIL_HEADER_BYTES = 4096;
    private static final int MAX_CHUNK_COMPRESSED_BYTES = 4 * 1024 * 1024;
    private static final int MAX_RETAINED_SCRATCH_BYTES = 256 * 1024;
    private static final long NBT_ACCOUNTER_LIMIT_BYTES = 4L * 1024L * 1024L;
    private static final int STREAM_BUF_SIZE = 8192;

    public record RegionKey(String dimensionId, int regionX, int regionZ) {}

    public record RegionDirScan(int regionFileCount, long existingChunkCount) {}

    private record FileStatEntry(long fileSize, long lastModifiedMillis, BitSet bits) {}

    private static final class ScratchBuffers {
        final ByteBuffer headerBuf = ByteBuffer.allocate(ANVIL_HEADER_BYTES).order(ByteOrder.BIG_ENDIAN);
        final ByteBuffer chunkHdr = ByteBuffer.allocate(5).order(ByteOrder.BIG_ENDIAN);
        byte[] compressed = new byte[16 * 1024];

        byte[] ensureCompressed(int len) {
            if (len <= compressed.length) {
                return compressed;
            }
            byte[] next = new byte[len];
            if (len <= MAX_RETAINED_SCRATCH_BYTES) {
                compressed = next;
            }
            return next;
        }
    }

    private static final ThreadLocal<ScratchBuffers> SCRATCH = ThreadLocal.withInitial(ScratchBuffers::new);

    private final Map<RegionKey, BitSet> lruCache;
    private final ConcurrentHashMap<Path, FileStatEntry> fileStatCache = new ConcurrentHashMap<>();
    private final int maxCachedRegions;
    private final AtomicLong diskHeaderReads = new AtomicLong();
    private final AtomicLong cacheHits = new AtomicLong();

    public RegionBitmapIndex() {
        this(MAX_CACHED_REGIONS);
    }

    public RegionBitmapIndex(int maxCachedRegions) {
        int cap = Math.max(16, maxCachedRegions);
        this.maxCachedRegions = cap;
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
        String suffix = "r." + rx + "." + rz + ".mca";
        fileStatCache.keySet().removeIf(p -> p.getFileName() != null && suffix.equals(p.getFileName().toString()));
    }

    public void invalidateDimension(String dimensionId) {
        synchronized (lruCache) {
            lruCache.keySet().removeIf(k -> k.dimensionId().equals(dimensionId));
        }
        fileStatCache.clear();
    }

    public void clear() {
        synchronized (lruCache) {
            lruCache.clear();
        }
        fileStatCache.clear();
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
     * {@code Status} is {@code minecraft:full} (never border proto-chunks!). Unchanged {@code .mca}
     * files (matching size + mtime) are served from cache with zero disk I/O or heap allocation.
     */
    public RegionDirScan scanRegionDirectory(String dimensionId, Path regionDir) {
        if (regionDir == null || !Files.isDirectory(regionDir)) {
            return new RegionDirScan(0, 0L);
        }
        int regionFiles = 0;
        long existingChunks = 0L;
        ScratchBuffers scratch = SCRATCH.get();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(regionDir, "r.*.*.mca")) {
            for (Path path : stream) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                BasicFileAttributes attrs;
                try {
                    attrs = Files.readAttributes(path, BasicFileAttributes.class);
                } catch (IOException ignored) {
                    continue;
                }
                if (!attrs.isRegularFile()) {
                    continue;
                }
                regionFiles++;
                BitSet bits = readRegionFullChunksCached(path, attrs.size(), attrs.lastModifiedTime().toMillis(), scratch);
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
                                lruCache.put(key, (BitSet) bits.clone());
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
        BasicFileAttributes attrs;
        try {
            attrs = Files.readAttributes(mca, BasicFileAttributes.class);
        } catch (IOException ignored) {
            return new BitSet(1024);
        }
        if (!attrs.isRegularFile()) {
            return new BitSet(1024);
        }
        BitSet cached = readRegionFullChunksCached(mca, attrs.size(), attrs.lastModifiedTime().toMillis(), SCRATCH.get());
        return (BitSet) cached.clone();
    }

    private BitSet readRegionFullChunksCached(Path mca, long fileSize, long mtimeMillis, ScratchBuffers scratch) {
        FileStatEntry entry = fileStatCache.get(mca);
        if (entry != null && entry.fileSize() == fileSize && entry.lastModifiedMillis() == mtimeMillis) {
            cacheHits.incrementAndGet();
            return entry.bits();
        }
        BitSet bits = readRegionFullChunks(mca, scratch);
        if (!Thread.currentThread().isInterrupted()) {
            if (fileStatCache.size() >= maxCachedRegions * 2) {
                fileStatCache.clear();
            }
            fileStatCache.put(mca, new FileStatEntry(fileSize, mtimeMillis, bits));
        }
        return bits;
    }

    private BitSet readRegionFullChunks(Path mca, ScratchBuffers scratch) {
        BitSet bits = new BitSet(1024);
        ByteBuffer headerBuf = scratch.headerBuf;
        ByteBuffer chunkHdr = scratch.chunkHdr;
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

            for (int i = 0; i < 1024; i++) {
                if (Thread.currentThread().isInterrupted()) {
                    return bits;
                }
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

                // External chunk file (.mcc, bit 7 set -> compressionType >= 128) has payloadLen == 1 (dataLen == 0)
                // and only occurs for oversized (>1 MiB) already-generated player/base chunks: treat as existing!
                if ((compressionType & 0x80) != 0) {
                    bits.set(i);
                    continue;
                }

                int dataLen = payloadLen - 1;
                if (dataLen <= 0 || dataLen > MAX_CHUNK_COMPRESSED_BYTES || byteOffset + 5L + dataLen > fileSize) {
                    continue;
                }

                byte[] compressed = scratch.ensureCompressed(dataLen);
                ByteBuffer dataBuf = ByteBuffer.wrap(compressed, 0, dataLen);
                if (!readFully(ch, dataBuf, byteOffset + 5L)) {
                    continue;
                }

                if (isCompressedChunkStatusFull(compressed, dataLen, compressionType)) {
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
     * Parses ONLY depth-0 root {@code TAG_String "status"|"Status"} via Minecraft 26.4's streaming
     * {@link CollectFields} visitor (zero nested allocation, immune to modded BE/structure fields,
     * halts stream immediately once root status is found).
     */
    static boolean isCompressedChunkStatusFull(byte[] data, int compressionType) {
        return isCompressedChunkStatusFull(data, data == null ? 0 : data.length, compressionType);
    }

    static boolean isCompressedChunkStatusFull(byte[] data, int dataLen, int compressionType) {
        if (data == null || dataLen <= 0) {
            return false;
        }
        try (InputStream raw = openDecompressedStream(data, dataLen, compressionType)) {
            if (raw == null) {
                return false;
            }
            try (DataInputStream dis = new DataInputStream(new BufferedInputStream(raw, STREAM_BUF_SIZE))) {
                CollectFields visitor = new CollectFields(
                        new FieldSelector(StringTag.TYPE, "status"),
                        new FieldSelector(StringTag.TYPE, "Status")
                );
                NbtIo.parse(dis, visitor, NbtAccounter.create(NBT_ACCOUNTER_LIMIT_BYTES));
                if (visitor.getResult() instanceof CompoundTag root) {
                    String status = root.getStringOr("status", "");
                    if (status.isEmpty()) {
                        status = root.getStringOr("Status", "");
                    }
                    return "minecraft:full".equals(status) || "full".equals(status);
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static InputStream openDecompressedStream(byte[] data, int dataLen, int compressionType) throws IOException {
        ByteArrayInputStream bais = new ByteArrayInputStream(data, 0, dataLen);
        return switch (compressionType) {
            case 1 -> new GZIPInputStream(bais, STREAM_BUF_SIZE);
            case 2 -> new InflaterInputStream(bais);
            case 3 -> bais;
            default -> null;
        };
    }

    /** Matches vanilla {@code RegionFile#getOffsetIndex(ChunkPos)}: {@code (cx & 31) + (cz & 31) * 32}. */
    public static int chunkBitIndex(int cx, int cz) {
        return (cx & 31) + ((cz & 31) << 5);
    }
}
