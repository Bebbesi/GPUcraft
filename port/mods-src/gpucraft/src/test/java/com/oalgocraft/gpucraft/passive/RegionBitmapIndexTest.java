package com.oalgocraft.gpucraft.passive;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class RegionBitmapIndexTest {
    /**
     * Writes a genuine Anvil {@code .mca} file containing ZLIB-compressed NBT chunks with the given
     * {@code Status} strings (e.g., {@code "minecraft:full"} vs {@code "minecraft:structure_starts"}).
     */
    static void writeRealAnvilMca(Path regionDir, int rx, int rz, Map<int[], String> localCoordToStatus) throws IOException {
        Files.createDirectories(regionDir);
        int sectorCount = 2 + localCoordToStatus.size();
        ByteBuffer fileBuf = ByteBuffer.allocate(sectorCount * 4096).order(ByteOrder.BIG_ENDIAN);

        int nextSector = 2;
        for (Map.Entry<int[], String> entry : localCoordToStatus.entrySet()) {
            int[] c = entry.getKey();
            String status = entry.getValue();
            int idx = (c[0] & 31) + ((c[1] & 31) << 5);

            byte[] compressed = compressChunkNbtWithStatus(status);
            fileBuf.putInt(idx * 4, (nextSector << 8) | 1);
            int sectorPos = nextSector * 4096;
            fileBuf.putInt(sectorPos, compressed.length + 1); // length includes compression byte
            fileBuf.put(sectorPos + 4, (byte) 2);             // compression type 2 = ZLIB
            fileBuf.position(sectorPos + 5);
            fileBuf.put(compressed);
            nextSector++;
        }

        Files.write(regionDir.resolve("r." + rx + "." + rz + ".mca"), fileBuf.array());
    }

    private static byte[] compressChunkNbtWithStatus(String status) throws IOException {
        return compressChunkNbt("status", status, false);
    }

    private static byte[] compressChunkNbt(String statusKey, String status, boolean prependNestedModdedStatus) throws IOException {
        ByteArrayOutputStream nbtOut = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(nbtOut)) {
            // Root TAG_Compound("")
            dos.writeByte(0x0A);
            dos.writeUTF("");
            // TAG_Int("DataVersion", 5136) — MC 26.4 DataVersion
            dos.writeByte(0x03);
            dos.writeUTF("DataVersion");
            dos.writeInt(5136);
            if (prependNestedModdedStatus) {
                // Nested compound mimicking modded block_entities / machines with a "status": "idle" tag BEFORE root status!
                dos.writeByte(0x0A);
                dos.writeUTF("block_entities");
                dos.writeByte(0x08);
                dos.writeUTF("status");
                dos.writeUTF("idle");
                dos.writeByte(0x08);
                dos.writeUTF("Status");
                dos.writeUTF("running");
                dos.writeByte(0x00); // end block_entities
            }
            // Root TAG_String("status" or "Status", status)
            dos.writeByte(0x08);
            dos.writeUTF(statusKey);
            dos.writeUTF(status);
            // TAG_End root
            dos.writeByte(0x00);
        }
        ByteArrayOutputStream zOut = new ByteArrayOutputStream();
        try (DeflaterOutputStream def = new DeflaterOutputStream(zOut)) {
            def.write(nbtOut.toByteArray());
        }
        return zOut.toByteArray();
    }

    @Test
    void detectsFullChunksAndDoesNotSkipProtoChunks(@TempDir Path tempDir) throws IOException {
        Path regionDir = tempDir.resolve("region");

        Map<int[], String> r00 = new LinkedHashMap<>();
        r00.put(new int[]{0, 0}, "minecraft:full");
        r00.put(new int[]{5, 12}, "minecraft:full");
        r00.put(new int[]{31, 31}, "full");
        // Border proto-chunks written by MC 26.4 must NOT be treated as already-generated!
        r00.put(new int[]{1, 0}, "minecraft:structure_starts");
        r00.put(new int[]{2, 0}, "minecraft:empty");
        r00.put(new int[]{3, 0}, "minecraft:noise");
        r00.put(new int[]{4, 0}, "minecraft:features");
        writeRealAnvilMca(regionDir, 0, 0, r00);

        Map<int[], String> rNeg = new LinkedHashMap<>();
        rNeg.put(new int[]{31, 31}, "minecraft:full");           // chunk (-1, -1)
        rNeg.put(new int[]{0, 0}, "minecraft:full");             // chunk (-32, -32)
        rNeg.put(new int[]{30, 31}, "minecraft:structure_starts"); // chunk (-2, -1) proto-chunk!
        writeRealAnvilMca(regionDir, -1, -1, rNeg);

        RegionBitmapIndex index = new RegionBitmapIndex();
        String dim = "minecraft:overworld";

        // FULL chunks -> true
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 0, 0));
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 5, 12));
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 31, 31));
        assertTrue(index.hasChunkOnDisk(dim, regionDir, -1, -1));
        assertTrue(index.hasChunkOnDisk(dim, regionDir, -32, -32));

        // Proto-chunks -> MUST return false so Mode 2 pre-generates them to FULL!
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 1, 0), "structure_starts proto-chunk must not be skipped");
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 2, 0), "empty proto-chunk must not be skipped");
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 3, 0), "noise proto-chunk must not be skipped");
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 4, 0), "features proto-chunk must not be skipped");
        assertFalse(index.hasChunkOnDisk(dim, regionDir, -2, -1), "negative proto-chunk must not be skipped");

        // Absent chunk & missing region -> false
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 15, 15));
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 100, 100));

        // Directory scan counts ONLY the 5 FULL chunks (ignoring all 5 proto-chunks!)
        RegionBitmapIndex.RegionDirScan scan = index.scanRegionDirectory(dim, regionDir);
        assertEquals(2, scan.regionFileCount());
        assertEquals(5L, scan.existingChunkCount(), "Only minecraft:full chunks must count toward existingChunkCount");

        // markGenerated immediately reflects in cache without disk write
        index.markGenerated(dim, 1, 0);
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 1, 0));
        assertTrue(index.cacheHits() > 0);
    }

    @Test
    void handlesLowercaseStatusNestedModdedCompoundsAndExternalMcc(@TempDir Path tempDir) throws IOException {
        Path regionDir = tempDir.resolve("region");
        Files.createDirectories(regionDir);

        // Build a region file with 4 special chunks:
        // (0,0): MC 26.4 lowercase "status"="minecraft:full" preceded by nested block_entities.status="idle" -> MUST BE TRUE
        // (1,0): Legacy uppercase "Status"="minecraft:full" preceded by nested block_entities.Status="running" -> MUST BE TRUE
        // (2,0): Proto-chunk lowercase "status"="minecraft:noise" with nested block_entities.status="minecraft:full" -> MUST BE FALSE
        // (3,0): External .mcc chunk (compressionType = 0x82, payloadLen = 1 / dataLen = 0) -> MUST BE TRUE
        ByteBuffer fileBuf = ByteBuffer.allocate(6 * 4096).order(ByteOrder.BIG_ENDIAN);

        byte[] c0 = compressChunkNbt("status", "minecraft:full", true);
        writeSectorChunk(fileBuf, 0, 0, 2, (byte) 2, c0);

        byte[] c1 = compressChunkNbt("Status", "minecraft:full", true);
        writeSectorChunk(fileBuf, 1, 0, 3, (byte) 2, c1);

        // Nested "status": "minecraft:full" inside a proto-chunk must NOT produce a false positive!
        ByteArrayOutputStream protoOut = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(protoOut)) {
            dos.writeByte(0x0A); dos.writeUTF("");
            dos.writeByte(0x0A); dos.writeUTF("structures");
            dos.writeByte(0x08); dos.writeUTF("status"); dos.writeUTF("minecraft:full");
            dos.writeByte(0x00);
            dos.writeByte(0x08); dos.writeUTF("status"); dos.writeUTF("minecraft:noise");
            dos.writeByte(0x00);
        }
        ByteArrayOutputStream protoZ = new ByteArrayOutputStream();
        try (DeflaterOutputStream def = new DeflaterOutputStream(protoZ)) {
            def.write(protoOut.toByteArray());
        }
        writeSectorChunk(fileBuf, 2, 0, 4, (byte) 2, protoZ.toByteArray());

        // External .mcc chunk: payloadLen = 1 (dataLen = 0), compressionType = 0x82 (bit 7 set)
        int idx3 = (3 & 31);
        fileBuf.putInt(idx3 * 4, (5 << 8) | 1);
        fileBuf.putInt(5 * 4096, 1);
        fileBuf.put(5 * 4096 + 4, (byte) 0x82);

        Files.write(regionDir.resolve("r.0.0.mca"), fileBuf.array());

        RegionBitmapIndex index = new RegionBitmapIndex();
        String dim = "minecraft:overworld";

        assertTrue(index.hasChunkOnDisk(dim, regionDir, 0, 0),
                "MC 26.4 lowercase status=minecraft:full after nested block_entities.status=idle must return true");
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 1, 0),
                "Uppercase Status=minecraft:full after nested block_entities must return true");
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 2, 0),
                "Proto-chunk with nested status=minecraft:full must return false");
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 3, 0),
                "External .mcc chunk (compressionType bit 7 set, dataLen=0) must be treated as existing");

        RegionBitmapIndex.RegionDirScan scan = index.scanRegionDirectory(dim, regionDir);
        assertEquals(3L, scan.existingChunkCount());
    }

    @Test
    void unchangedMcaFilesSkipDiskReadsAndModifiedFilesInvalidate(@TempDir Path tempDir) throws IOException {
        Path regionDir = tempDir.resolve("region");
        Map<int[], String> r00 = new LinkedHashMap<>();
        r00.put(new int[]{0, 0}, "minecraft:full");
        r00.put(new int[]{1, 0}, "minecraft:full");
        writeRealAnvilMca(regionDir, 0, 0, r00);

        RegionBitmapIndex index = new RegionBitmapIndex();
        String dim = "minecraft:overworld";

        RegionBitmapIndex.RegionDirScan first = index.scanRegionDirectory(dim, regionDir);
        assertEquals(2L, first.existingChunkCount());
        long readsAfterFirst = index.diskHeaderReads();
        assertEquals(1L, readsAfterFirst);

        // Second scan on unchanged .mca must serve from stat cache (zero extra disk reads)
        RegionBitmapIndex.RegionDirScan second = index.scanRegionDirectory(dim, regionDir);
        assertEquals(2L, second.existingChunkCount());
        assertEquals(readsAfterFirst, index.diskHeaderReads(), "Unchanged .mca must not re-read disk");
        assertTrue(index.cacheHits() > 0, "Stat cache hit must increment cacheHits");

        // Writing a 3rd chunk changes file size -> must invalidate stat cache and re-read
        r00.put(new int[]{2, 0}, "minecraft:full");
        writeRealAnvilMca(regionDir, 0, 0, r00);

        RegionBitmapIndex.RegionDirScan third = index.scanRegionDirectory(dim, regionDir);
        assertEquals(3L, third.existingChunkCount());
        assertEquals(readsAfterFirst + 1L, index.diskHeaderReads(), "Modified .mca must re-read disk");
    }

    private static void writeSectorChunk(ByteBuffer fileBuf, int lx, int lz, int sector, byte compression, byte[] payload) {
        int idx = (lx & 31) + ((lz & 31) << 5);
        fileBuf.putInt(idx * 4, (sector << 8) | 1);
        int pos = sector * 4096;
        fileBuf.putInt(pos, payload.length + 1);
        fileBuf.put(pos + 4, compression);
        fileBuf.position(pos + 5);
        fileBuf.put(payload);
    }

    @Test
    void lruCacheRespectsCapacityBound(@TempDir Path tempDir) throws IOException {
        Path regionDir = tempDir.resolve("region");
        RegionBitmapIndex index = new RegionBitmapIndex(16);
        for (int rx = 0; rx < 32; rx++) {
            index.hasChunkOnDisk("test:dim", regionDir, rx * 32, 0);
        }
        assertTrue(index.cachedRegionCount() <= 16, "LRU cache must stay bounded");
    }
}
