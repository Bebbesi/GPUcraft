package com.techoptimizer.update;

import com.techoptimizer.api.LodLevel;
import com.techoptimizer.api.OptimizationPreset;
import com.techoptimizer.api.VisualDecision;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdaptiveUpdateManagerTest {
    @Test
    void scalesIntervalsByOptimizationPreset() {
        AdaptiveUpdateManager balanced = new AdaptiveUpdateManager(AdaptiveUpdateSettings.forPreset(OptimizationPreset.BALANCED, true));
        AdaptiveUpdateManager performance = new AdaptiveUpdateManager(AdaptiveUpdateSettings.forPreset(OptimizationPreset.PERFORMANCE, true));
        AdaptiveUpdateManager quality = new AdaptiveUpdateManager(AdaptiveUpdateSettings.forPreset(OptimizationPreset.QUALITY, true));

        assertEquals(1, balanced.getEffectiveIntervalTicks(LodLevel.LOD0));
        assertEquals(2, balanced.getEffectiveIntervalTicks(LodLevel.LOD1));
        assertEquals(4, balanced.getEffectiveIntervalTicks(LodLevel.LOD2));
        assertEquals(8, balanced.getEffectiveIntervalTicks(LodLevel.LOD3));

        assertEquals(4, performance.getEffectiveIntervalTicks(LodLevel.LOD1));
        assertEquals(8, performance.getEffectiveIntervalTicks(LodLevel.LOD2));

        assertEquals(1, quality.getEffectiveIntervalTicks(LodLevel.LOD1));
        assertEquals(2, quality.getEffectiveIntervalTicks(LodLevel.LOD2));
    }

    @Test
    void deterministicPhaseStaggeringDistributesUpdatesAcrossTicks() {
        AdaptiveUpdateManager manager = new AdaptiveUpdateManager(AdaptiveUpdateSettings.forPreset(OptimizationPreset.BALANCED, true));
        int interval = 4;
        int[] bucketCounts = new int[interval];

        for (int x = 0; x < 20; x++) {
            for (int z = 0; z < 20; z++) {
                long posLong = new BlockPos(x, 64, z).asLong();
                int phase = manager.computePhaseOffset(posLong, interval);
                assertTrue(phase >= 0 && phase < interval);
                bucketCounts[phase]++;

                // Verify the machine updates on exactly one tick per 4-tick cycle.
                int updatesInCycle = 0;
                for (long tick = 0; tick < interval; tick++) {
                    if (manager.isUpdateTickWithInterval(posLong, tick, interval)) {
                        updatesInCycle++;
                    }
                }
                assertEquals(1, updatesInCycle);
            }
        }

        // All 4 phase buckets should be populated across 400 machines.
        for (int count : bucketCounts) {
            assertTrue(count > 50, "Expected balanced phase distribution, got " + count);
        }
    }

    @Test
    void evaluateVisualDecisionHandlesCullingAndWhitelist() {
        AdaptiveUpdateManager manager = new AdaptiveUpdateManager(AdaptiveUpdateSettings.forPreset(OptimizationPreset.BALANCED, true));
        long posLong = new BlockPos(10, 64, 10).asLong();

        VisualDecision whitelisted = manager.evaluateVisualDecision(posLong, 1L, LodLevel.LOD3, false, true, true, true);
        assertEquals(VisualDecision.FULL, whitelisted);

        VisualDecision outOfFrustum = manager.evaluateVisualDecision(posLong, 1L, LodLevel.LOD0, false, false, false, true);
        assertFalse(outOfFrustum.shouldExtractAndSubmit());
        assertEquals("outside_frustum", outOfFrustum.reason());

        VisualDecision occluded = manager.evaluateVisualDecision(posLong, 1L, LodLevel.LOD0, true, true, false, true);
        assertFalse(occluded.shouldExtractAndSubmit());
        assertEquals("occluded", occluded.reason());

        VisualDecision suspended = manager.evaluateVisualDecision(posLong, 1L, LodLevel.SUSPENDED, true, false, false, true);
        assertFalse(suspended.shouldExtractAndSubmit());
        assertEquals(LodLevel.SUSPENDED, suspended.lodLevel());
    }
}
