package com.oalgocraft.gpucraft.pregen;

import net.minecraft.server.level.ChunkResult;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class PregenSchedulerTest {
    private static CompletableFuture<ChunkResult<ChunkAccess>> completedOk() {
        return CompletableFuture.completedFuture(ChunkResult.of(null));
    }

    private static CompletableFuture<ChunkResult<ChunkAccess>> completedError(String msg) {
        return CompletableFuture.completedFuture(ChunkResult.error(msg));
    }

    @Test
    void weightedPriorityRoundRobinFavorsHigherPriorityDimension() {
        List<String> dispatched = new ArrayList<>();
        PregenScheduler scheduler = new PregenScheduler((job, x, z) -> {
            dispatched.add(job.dimensionId());
            return completedOk();
        });
        scheduler.configure(new PregenConfig(8, 4, 4, 30_000_000L, 40_000_000L, 16));

        assertTrue(scheduler.startJob(new PregenJob(null, "minecraft:overworld", 64, 3)));
        assertTrue(scheduler.startJob(new PregenJob(null, "minecraft:the_nether", 64, 1)));

        for (int t = 0; t < 4; t++) {
            scheduler.tickWithTiming(10_000_000L, true);
        }

        long overworldCount = dispatched.stream().filter("minecraft:overworld"::equals).count();
        long netherCount = dispatched.stream().filter("minecraft:the_nether"::equals).count();
        assertEquals(16, dispatched.size());
        assertEquals(12, overworldCount);
        assertEquals(4, netherCount);
    }

    @Test
    void msptThrottleAndPauseRespectBudgets() {
        List<CompletableFuture<ChunkResult<ChunkAccess>>> pending = new ArrayList<>();
        PregenScheduler scheduler = new PregenScheduler((job, x, z) -> {
            CompletableFuture<ChunkResult<ChunkAccess>> f = new CompletableFuture<>();
            pending.add(f);
            return f;
        });
        scheduler.configure(new PregenConfig(4, 4, 2, 30_000_000L, 40_000_000L, 16));
        scheduler.startJob(new PregenJob(null, "minecraft:overworld", 64, 1));

        // No spare time -> 0 dispatched
        scheduler.tickWithTiming(5_000_000L, false);
        assertEquals(0, pending.size());

        // Above pause MSPT -> 0 dispatched
        scheduler.tickWithTiming(45_000_000L, true);
        assertEquals(0, pending.size());

        // In throttle band -> capped to 1 in-flight & 1 dispatch
        scheduler.tickWithTiming(35_000_000L, true);
        assertEquals(1, pending.size());
        assertEquals(1, scheduler.globalInFlight());

        // Still throttled with 1 in-flight -> cannot dispatch a second
        scheduler.tickWithTiming(35_000_000L, true);
        assertEquals(1, pending.size());

        // Drop below throttle -> can dispatch up to 2 more
        scheduler.tickWithTiming(15_000_000L, true);
        assertEquals(3, pending.size());
        assertEquals(3, scheduler.globalInFlight());

        pending.forEach(f -> f.complete(ChunkResult.of(null)));
        assertEquals(0, scheduler.globalInFlight());
        assertEquals(3L, scheduler.job("minecraft:overworld").completedCount());
    }

    @Test
    void pauseResumeAndErrorCircuitBreakerWorkSafely() {
        PregenScheduler scheduler = new PregenScheduler((job, x, z) -> {
            if ("mod:broken".equals(job.dimensionId())) {
                return completedError("simulated failure");
            }
            return completedOk();
        });
        scheduler.configure(new PregenConfig(4, 2, 4, 30_000_000L, 40_000_000L, 3));

        scheduler.startJob(new PregenJob(null, "mod:broken", 64, 1));
        scheduler.startJob(new PregenJob(null, "minecraft:overworld", 64, 1));

        // Pause prevents all dispatches
        scheduler.pause();
        scheduler.tickWithTiming(5_000_000L, true);
        assertEquals(0L, scheduler.job("minecraft:overworld").completedCount());

        // Resume allows progress; broken dim should auto-pause after 3 consecutive errors
        scheduler.resume();
        for (int t = 0; t < 4; t++) {
            scheduler.tickWithTiming(5_000_000L, true);
        }

        PregenJob broken = scheduler.job("mod:broken");
        PregenJob overworld = scheduler.job("minecraft:overworld");
        assertTrue(broken.pausedByError(), "Broken job should auto-pause after maxConsecutiveErrors");
        assertEquals(3L, broken.failedCount());
        assertTrue(overworld.completedCount() > 3L, "Healthy dimension must continue progressing");

        // Clean shutdown clears jobs and pauses
        scheduler.shutdown();
        assertTrue(scheduler.isPaused());
        assertEquals(0, scheduler.activeJobCount());
    }

    @Test
    void configRejectsInvalidBounds() {
        assertThrows(IllegalArgumentException.class,
                () -> new PregenConfig(0, 1, 1, 30_000_000L, 40_000_000L, 16));
        assertThrows(IllegalArgumentException.class,
                () -> new PregenConfig(4, 1, 2, 40_000_000L, 30_000_000L, 16));
        assertThrows(IllegalArgumentException.class,
                () -> new PregenConfig(4, 1, 2, 30_000_000L, 40_000_000L, 0));
    }
}
