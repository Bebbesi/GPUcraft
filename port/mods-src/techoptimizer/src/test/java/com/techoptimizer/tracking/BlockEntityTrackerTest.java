package com.techoptimizer.tracking;

import com.techoptimizer.api.OptimizationPreset;
import com.techoptimizer.api.TechMachineCategory;
import com.techoptimizer.api.TrackedMachineState;
import com.techoptimizer.detection.DetectionPolicy;
import com.techoptimizer.detection.DetectionResult;
import com.techoptimizer.detection.ModDetectionManager;
import com.techoptimizer.lod.LODManager;
import com.techoptimizer.lod.LodSettings;
import com.techoptimizer.update.AdaptiveUpdateManager;
import com.techoptimizer.update.AdaptiveUpdateSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockEntityTrackerTest {
    private static BlockEntityTracker createTracker() {
        DetectionPolicy policy = new DetectionPolicy() {
            @Override public boolean isWhitelisted(String id) { return false; }
            @Override public boolean isBlacklisted(String id) { return false; }
            @Override public boolean isModExcluded(String modId) { return false; }
            @Override public boolean hasCustomRenderer(BlockEntityType<?> type) { return false; }
        };
        ModDetectionManager detection = new ModDetectionManager(policy);
        LODManager lod = new LODManager(LodSettings.fixed(true, 16, 32, 64, 128, 3.0));
        AdaptiveUpdateManager update = new AdaptiveUpdateManager(AdaptiveUpdateSettings.forPreset(OptimizationPreset.BALANCED, true));
        return new BlockEntityTracker(detection, lod, update);
    }

    private static DetectionResult sampleDetection(String id) {
        return new DetectionResult(id, "create", true, TechMachineCategory.PROCESSING_MACHINE, true, false, false, false, "create", "test");
    }

    @Test
    void indexesByChunkAndSupportsChunkAndBlockRemoval() {
        BlockEntityTracker tracker = createTracker();
        BlockPos p1 = new BlockPos(2, 64, 3);     // chunk (0, 0)
        BlockPos p2 = new BlockPos(5, 65, 7);     // chunk (0, 0)
        BlockPos p3 = new BlockPos(20, 64, 20);   // chunk (1, 1)

        DetectionResult det = sampleDetection("create:mechanical_press");
        tracker.evaluateEntry(p1.asLong(), p1, det, 0, 64, 0, true, false, true);
        tracker.evaluateEntry(p2.asLong(), p2, det, 0, 64, 0, true, false, true);
        tracker.evaluateEntry(p3.asLong(), p3, det, 0, 64, 0, true, false, true);

        assertEquals(3, tracker.getTrackedCount());
        assertEquals(2, tracker.getChunkCount());
        assertEquals(2, tracker.getTrackedInChunk(new ChunkPos(0, 0)).size());
        assertEquals(1, tracker.getTrackedInChunk(1, 1).size());

        tracker.removeBlockEntity(p1);
        assertEquals(2, tracker.getTrackedCount());
        assertEquals(1, tracker.getTrackedInChunk(0, 0).size());

        tracker.removeChunk(0, 0);
        assertEquals(1, tracker.getTrackedCount());
        assertEquals(1, tracker.getChunkCount());
        assertTrue(tracker.getTrackedState(p3).isPresent());

        tracker.clear();
        assertEquals(0, tracker.getTrackedCount());
        assertEquals(0, tracker.getChunkCount());
    }

    @Test
    void amortizedTickRespectsBudgetAndUpdatesDistances() {
        BlockEntityTracker tracker = createTracker();
        tracker.setTickBudget(2, 10_000_000L);
        DetectionResult det = sampleDetection("mekanism:crusher");

        for (int i = 0; i < 5; i++) {
            BlockPos pos = new BlockPos(i * 4, 64, 0);
            tracker.evaluateEntry(pos.asLong(), pos, det, 0, 64, 0, true, false, true);
        }

        tracker.setCameraPosition(100.0, 64.0, 0.0);
        int processedTick1 = tracker.processAmortizedTick(1L);
        int processedTick2 = tracker.processAmortizedTick(2L);
        int processedTick3 = tracker.processAmortizedTick(3L);

        assertEquals(2, processedTick1);
        assertEquals(2, processedTick2);
        assertEquals(2, processedTick3);

        TrackedMachineState first = tracker.getTrackedState(new BlockPos(0, 64, 0)).orElseThrow();
        assertTrue(first.distanceSq() > 9000.0);
    }
}
