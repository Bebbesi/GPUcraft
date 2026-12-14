package com.techoptimizer.culling;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class OcclusionCullingManagerTest {

    @Test
    void openLineOfSightIsVisible() {
        OcclusionCullingManager manager = new OcclusionCullingManager(4.0, 10);
        OcclusionCullingManager.OccluderLookup emptyWorld = (x, y, z) -> false;

        boolean visible = manager.isBlockVisible(emptyWorld, 20, 64, 0, 0.5, 65.6, 0.5);
        assertTrue(visible, "Machine with unobstructed line of sight should be visible");
    }

    @Test
    void solidWallBetweenCameraAndMachineOccludesMachine() {
        OcclusionCullingManager manager = new OcclusionCullingManager(4.0, 10);
        // Solid 5x5 wall at x = 10, covering y = 62..68, z = -3..3
        OcclusionCullingManager.OccluderLookup wallLookup = (x, y, z) ->
            x == 10 && y >= 62 && y <= 68 && z >= -3 && z <= 3;

        boolean visible = manager.isBlockVisible(wallLookup, 15, 64, 0, 0.5, 65.5, 0.5);
        assertFalse(visible, "Machine behind a solid opaque wall should be occluded");
    }

    @Test
    void floorOrCeilingBetweenCameraAndMachineOccludesMachine() {
        OcclusionCullingManager manager = new OcclusionCullingManager(4.0, 10);
        // Solid floor/ceiling slab at y = 68 covering x = -5..5, z = -5..5
        OcclusionCullingManager.OccluderLookup ceilingLookup = (x, y, z) ->
            y == 68 && x >= -5 && x <= 5 && z >= -5 && z <= 5;

        // Camera upstairs at y=72, machine downstairs at y=64
        boolean visibleFromAbove = manager.isBlockVisible(ceilingLookup, 0, 64, 0, 0.5, 72.5, 0.5);
        assertFalse(visibleFromAbove, "Machine below a solid floor should be occluded");

        // Camera downstairs at y=63, machine upstairs at y=72
        boolean visibleFromBelow = manager.isBlockVisible(ceilingLookup, 0, 72, 0, 0.5, 63.5, 0.5);
        assertFalse(visibleFromBelow, "Machine above a solid ceiling should be occluded");
    }

    @Test
    void partiallyExposedCornerRemainsVisibleConservatively() {
        OcclusionCullingManager manager = new OcclusionCullingManager(4.0, 10);
        // Wall only blocks z <= -1, leaving z >= 0 open so the machine's +Z corners peek out
        // while the center and -Z corners are blocked from camera at z = -1.5.
        OcclusionCullingManager.OccluderLookup halfWall = (x, y, z) ->
            x == 10 && y >= 60 && y <= 70 && z <= -1;

        boolean visible = manager.isBlockVisible(halfWall, 15, 64, 0, 0.5, 65.5, -1.5);
        assertTrue(visible, "Partially peeking machine must remain visible conservatively");
    }

    @Test
    void nearMachineIsNeverOccluded() {
        OcclusionCullingManager manager = new OcclusionCullingManager(4.0, 10);
        OcclusionCullingManager.OccluderLookup allSolid = (x, y, z) -> true;

        boolean visible = manager.isBlockVisible(allSolid, 2, 64, 0, 0.5, 64.5, 0.5);
        assertTrue(visible, "Machines within minOcclusionDistance must never be culled");
    }

    @Test
    void cacheHitsAndInvalidatesOnTtlCameraMoveAndSectionInvalidation() {
        OcclusionCullingManager manager = new OcclusionCullingManager(4.0, 5);
        Set<BlockPos> occluders = new HashSet<>();
        for (int y = 62; y <= 68; y++) {
            for (int z = -3; z <= 3; z++) {
                occluders.add(new BlockPos(10, y, z));
            }
        }
        AtomicInteger lookupCalls = new AtomicInteger();
        OcclusionCullingManager.OccluderLookup countingLookup = (x, y, z) -> {
            lookupCalls.incrementAndGet();
            return occluders.contains(new BlockPos(x, y, z));
        };

        manager.onClientTick(1L);
        assertFalse(manager.isBlockVisible(countingLookup, 15, 64, 0, 0.5, 65.5, 0.5));
        int callsAfterFirst = lookupCalls.get();
        assertTrue(callsAfterFirst > 0);

        // Same tick, same camera cell -> must hit cache (0 additional lookups)
        manager.onClientTick(2L);
        assertFalse(manager.isBlockVisible(countingLookup, 15, 64, 0, 0.5, 65.5, 0.5));
        assertTrue(lookupCalls.get() == callsAfterFirst, "Cache hit should perform zero occluder lookups");

        // Remove wall and invalidate chunk section -> must re-evaluate and become visible
        occluders.clear();
        manager.invalidateChunkSection(15 >> 4, 64 >> 4, 0 >> 4);
        assertTrue(manager.isBlockVisible(countingLookup, 15, 64, 0, 0.5, 65.5, 0.5));

        // Add wall back, advance beyond TTL -> must re-evaluate and become occluded
        for (int y = 62; y <= 68; y++) {
            for (int z = -3; z <= 3; z++) {
                occluders.add(new BlockPos(10, y, z));
            }
        }
        manager.onClientTick(20L);
        assertFalse(manager.isBlockVisible(countingLookup, 15, 64, 0, 0.5, 65.5, 0.5));

        // Move camera to a new cell -> must re-evaluate
        int callsBeforeMove = lookupCalls.get();
        manager.isBlockVisible(countingLookup, 15, 64, 0, 4.5, 65.5, 0.5);
        assertTrue(lookupCalls.get() > callsBeforeMove, "Moving camera cell should invalidate cached visibility");
    }
}
