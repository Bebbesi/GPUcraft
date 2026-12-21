package com.oalgocraft.gpucraft.passive;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RegionBitmapIndexTest {
    private static void writeSyntheticMca(Path regionDir, int rx, int rz, int[][] presentLocalCoords) throws IOException {
        Files.createDirectories(regionDir);
        ByteBuffer buf = ByteBuffer.allocate(8192).order(ByteOrder.BIG_ENDIAN);
        for (int[] c : presentLocalCoords) {
            int idx = (c[0] & 31) + ((c[1] & 31) << 5);
            // Non-zero Anvil location entry: sector offset 2, 1 sector -> (2 << 8) | 1
            buf.putInt(idx * 4, (2 << 8) | 1);
        }
        Files.write(regionDir.resolve("r." + rx + "." + rz + ".mca"), buf.array());
    }

    @Test
    void detectsExistingAndNeverLoadedChunksFromAnvilHeaders(@TempDir Path tempDir) throws IOException {
        Path regionDir = tempDir.resolve("region");
        writeSyntheticMca(regionDir, 0, 0, new int[][]{{0, 0}, {5, 12}, {31, 31}});
        writeSyntheticMca(regionDir, -1, -1, new int[][]{{31, 31}, {0, 0}}); // (-1, -1) and (-32, -32)

        RegionBitmapIndex index = new RegionBitmapIndex();
        String dim = "minecraft:overworld";

        assertTrue(index.hasChunkOnDisk(dim, regionDir, 0, 0));
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 5, 12));
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 31, 31));
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 1, 0));
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 15, 15));

        // Negative chunk coordinates map to r.-1.-1.mca via arithmetic shift (cx >> 5)
        assertTrue(index.hasChunkOnDisk(dim, regionDir, -1, -1));
        assertTrue(index.hasChunkOnDisk(dim, regionDir, -32, -32));
        assertFalse(index.hasChunkOnDisk(dim, regionDir, -2, -1));

        // Missing region file -> never loaded
        assertFalse(index.hasChunkOnDisk(dim, regionDir, 100, 100));

        // markGenerated immediately reflects in cache without disk write
        index.markGenerated(dim, 1, 0);
        assertTrue(index.hasChunkOnDisk(dim, regionDir, 1, 0));
        assertTrue(index.cacheHits() > 0);

        RegionBitmapIndex.RegionDirScan scan = index.scanRegionDirectory(dim, regionDir);
        assertEquals(2, scan.regionFileCount());
        assertEquals(5L, scan.existingChunkCount());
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
