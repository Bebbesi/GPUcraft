package com.oalgocraft.gpucraft.passive;

import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class PassivePregenCoordinatorTest {
    private static void writeMcaChunks(Path regionDir, int rx, int rz, int[][] localCoords) throws IOException {
        java.util.Map<int[], String> map = new java.util.LinkedHashMap<>();
        for (int[] c : localCoords) {
            map.put(c, "minecraft:full");
        }
        RegionBitmapIndexTest.writeRealAnvilMca(regionDir, rx, rz, map);
    }

    @Test
    void prioritizesUnexploredDimsSkipsExistingAndYieldsOnActivity(@TempDir Path tempDir) throws IOException {
        Path owRegion = tempDir.resolve("ow").resolve("region");
        Path aetherRegion = tempDir.resolve("aether").resolve("region");
        Files.createDirectories(aetherRegion);
        // Simulate MC 26.4 border proto-chunks in Aether (200 structure_starts + only 2 FULL -> MUST still be UNEXPLORED!)
        java.util.Map<int[], String> aetherProto = new java.util.LinkedHashMap<>();
        aetherProto.put(new int[]{10, 10}, "minecraft:full");
        aetherProto.put(new int[]{11, 10}, "minecraft:full");
        for (int px = 12; px < 22; px++) {
            for (int pz = 0; pz < 20; pz++) {
                aetherProto.put(new int[]{px, pz}, "minecraft:structure_starts");
            }
        }
        RegionBitmapIndexTest.writeRealAnvilMca(aetherRegion, 0, 0, aetherProto);

        // Populate Overworld with 80 existing chunks (> threshold 64 -> PARTIAL) including (0,0), (1,0), (0,1)
        int[][] owExisting = new int[80][2];
        int k = 0;
        for (int x = 0; x < 10 && k < 80; x++) {
            for (int z = 0; z < 8 && k < 80; z++) {
                owExisting[k++] = new int[]{x, z};
            }
        }
        writeMcaChunks(owRegion, 0, 0, owExisting);

        RegionBitmapIndex regionIndex = new RegionBitmapIndex();
        ChunkCoordLockTable lockTable = new ChunkCoordLockTable();
        PassiveYieldController yieldController = new PassiveYieldController();
        yieldController.setYieldCooldownSeconds(10);
        yieldController.setActiveBurstThresholdPerSec(4);
        PregenCheckpointStore cpStore = new PregenCheckpointStore();

        List<String> dispatchedDims = new ArrayList<>();
        Set<Long> dispatchedOwCoords = new HashSet<>();
        List<CompletableFuture<ChunkResult<ChunkAccess>>> pending = new ArrayList<>();

        PassivePregenCoordinator.LevelBridge mockBridge = new PassivePregenCoordinator.LevelBridge() {
            @Override
            public boolean isChunkAlreadyLoaded(String dimId, ServerLevel level, int cx, int cz) {
                return false;
            }

            @Override
            public int loadedChunkCount(String dimId, ServerLevel level) {
                return 0;
            }

            @Override
            public CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String dimId, ServerLevel level, int cx, int cz) {
                dispatchedDims.add(dimId);
                if ("minecraft:overworld".equals(dimId)) {
                    dispatchedOwCoords.add(ChunkPos.pack(cx, cz));
                }
                CompletableFuture<ChunkResult<ChunkAccess>> f = new CompletableFuture<>();
                pending.add(f);
                return f;
            }
        };

        PassivePregenCoordinator coord = new PassivePregenCoordinator(
                regionIndex, lockTable, yieldController, cpStore, mockBridge);
        coord.configureBounds(4, 2, 2, 64);

        List<DimensionDiscoveryService.DiscoveredDimension> discovered = coord.discoverDimensionsSync(
                List.of(
                        new DimensionDiscoveryService.DimensionInput("minecraft:overworld", owRegion, 64),
                        new DimensionDiscoveryService.DimensionInput("aether:the_aether", aetherRegion, 64)
                ),
                null,
                null
        );
        assertEquals(2, discovered.size());
        assertEquals(DimensionDiscoveryService.Tier.PARTIAL, coord.tasks().get("minecraft:overworld").tier());
        assertEquals(DimensionDiscoveryService.Tier.UNEXPLORED, coord.tasks().get("aether:the_aether").tier());
        assertEquals(DimensionDiscoveryService.PRIORITY_UNEXPLORED, coord.tasks().get("aether:the_aether").priority());

        coord.refillCandidatesSync();

        // Overworld existing chunks (0,0)..(9,7) MUST have been skipped!
        assertTrue(coord.tasks().get("minecraft:overworld").skippedExisting() > 0,
                "Already-generated Overworld .mca chunks must be skipped");

        long t0 = 1_000_000_000L;
        // Tick with 0 players, low MSPT -> dispatches UNEXPLORED Aether first!
        int dispatched = coord.tickWithInputs(t0, 0, 5_000_000L, true, true, false);
        assertEquals(2, dispatched);
        assertTrue(dispatchedDims.stream().allMatch("aether:the_aether"::equals),
                "UNEXPLORED dimensions must be prioritized ahead of PARTIAL dimensions");

        // Verify per-chunk lock + ACTIVE_HANDOFF promotion + PassiveChunkContext unmarking on live request
        long firstAetherPos = ChunkPos.pack(0, 0);
        assertEquals(ChunkCoordLockTable.State.PASSIVE_IN_FLIGHT, lockTable.stateOf("aether:the_aether", firstAetherPos));
        assertTrue(PassiveChunkContext.isPassiveChunk(firstAetherPos));
        coord.onLiveChunkRequest("aether:the_aether", 0, 0, t0);
        assertEquals(ChunkCoordLockTable.State.ACTIVE_HANDOFF, lockTable.stateOf("aether:the_aether", firstAetherPos));
        assertFalse(PassiveChunkContext.isPassiveChunk(firstAetherPos),
                "Handed-off chunk must immediately be unmarked passive so it runs as Mode 1 active");
        assertEquals(1L, lockTable.activeHandoffs());

        // Instant yield during cooldown triggered by live handoff!
        assertEquals(0, coord.tickWithInputs(t0 + 1_000_000_000L, 0, 5_000_000L, true, true, false));
        assertEquals(PassiveYieldController.YieldReason.ACTIVE_BURST, yieldController.lastReason());

        // Players online -> yields with PLAYERS_ONLINE
        assertEquals(0, coord.tickWithInputs(t0 + 30_000_000_000L, 1, 5_000_000L, true, true, false));
        assertEquals(PassiveYieldController.YieldReason.PLAYERS_ONLINE, yieldController.lastReason());

        // Complete pending futures -> releases locks and marks region bitmap
        pending.forEach(f -> f.complete(ChunkResult.of(null)));
        pending.clear();
        assertEquals(0, lockTable.activeLockCount());
        assertEquals(0, coord.globalInFlight());
        assertEquals(2L, coord.tasks().get("aether:the_aether").completed());

        // Verify Overworld never dispatches any of the 80 existing .mca coordinates
        coord.tasks().remove("aether:the_aether");
        long tAfterCooldown = t0 + 60_000_000_000L;
        for (int i = 0; i < 4; i++) {
            coord.tickWithInputs(tAfterCooldown + i * 50_000_000L, 0, 5_000_000L, true, true, false);
            pending.forEach(f -> f.complete(ChunkResult.of(null)));
            pending.clear();
        }
        for (int[] c : owExisting) {
            assertFalse(dispatchedOwCoords.contains(ChunkPos.pack(c[0], c[1])),
                    "Must NEVER dispatch already-existing .mca chunk (" + c[0] + "," + c[1] + ")");
        }

        // Checkpoint atomic save & restore
        Path cpFile = tempDir.resolve("data").resolve(PregenCheckpointStore.CHECKPOINT_FILENAME);
        PregenCheckpointStore.CheckpointState saved = coord.buildCheckpointState();
        assertTrue(cpStore.saveAtomic(cpFile, saved));
        PregenCheckpointStore.CheckpointState loaded = cpStore.load(cpFile);
        assertTrue(loaded.dimensions.containsKey("minecraft:overworld"));
        assertTrue(loaded.dimensions.get("minecraft:overworld").completed > 0);

        // Clean shutdown
        coord.shutdown();
        assertEquals(0, coord.tasks().size());
        assertEquals(0, lockTable.activeLockCount());
    }

    @Test
    void perDimensionErrorCircuitBreakerIsolatesBrokenDimension(@TempDir Path tempDir) throws IOException {
        Path brokenReg = tempDir.resolve("tf").resolve("region");
        Path healthyReg = tempDir.resolve("end").resolve("region");
        Files.createDirectories(brokenReg);
        Files.createDirectories(healthyReg);

        RegionBitmapIndex regionIndex = new RegionBitmapIndex();
        ChunkCoordLockTable lockTable = new ChunkCoordLockTable();
        PassiveYieldController yieldController = new PassiveYieldController();

        PassivePregenCoordinator.LevelBridge bridge = new PassivePregenCoordinator.LevelBridge() {
            @Override public boolean isChunkAlreadyLoaded(String d, ServerLevel l, int x, int z) { return false; }
            @Override public int loadedChunkCount(String d, ServerLevel l) { return 0; }
            @Override
            public CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String d, ServerLevel l, int x, int z) {
                if ("twilightforest:twilight_forest".equals(d)) {
                    return CompletableFuture.completedFuture(ChunkResult.error("Feature order cycle"));
                }
                return CompletableFuture.completedFuture(ChunkResult.of(null));
            }
        };

        PassivePregenCoordinator coord = new PassivePregenCoordinator(
                regionIndex, lockTable, yieldController, new PregenCheckpointStore(), bridge);
        coord.configureBounds(4, 2, 2, 64);

        coord.discoverDimensionsSync(
                List.of(
                        new DimensionDiscoveryService.DimensionInput("twilightforest:twilight_forest", brokenReg, 64),
                        new DimensionDiscoveryService.DimensionInput("minecraft:the_end", healthyReg, 64)
                ),
                null,
                null
        );
        coord.refillCandidatesSync();

        for (int t = 0; t < 20; t++) {
            coord.tickWithInputs(1_000_000_000L + t * 50_000_000L, 0, 5_000_000L, true, true, false);
        }

        PassivePregenCoordinator.PassiveDimTask tf = coord.tasks().get("twilightforest:twilight_forest");
        PassivePregenCoordinator.PassiveDimTask end = coord.tasks().get("minecraft:the_end");
        assertTrue(tf.pausedByError(), "Broken dimension must auto-pause after consecutive errors");
        assertEquals(PassivePregenCoordinator.MAX_CONSECUTIVE_ERRORS_PER_DIM, tf.failed());
        assertTrue(end.completed() > 10, "Healthy dimension must keep progressing uninterrupted");

        coord.shutdown();
    }

    @Test
    void dimensionStickinessAutosaveWindowSpikeBackoffAndPassiveOnlySessionWork(@TempDir Path tempDir) throws IOException {
        Path dimAReg = tempDir.resolve("a").resolve("region");
        Path dimBReg = tempDir.resolve("b").resolve("region");
        Files.createDirectories(dimAReg);
        Files.createDirectories(dimBReg);

        RegionBitmapIndex regionIndex = new RegionBitmapIndex();
        ChunkCoordLockTable lockTable = new ChunkCoordLockTable();
        PassiveYieldController yieldController = new PassiveYieldController();
        yieldController.setSpikeBackoffSeconds(5);

        List<String> dispatchedDims = new ArrayList<>();
        List<CompletableFuture<ChunkResult<ChunkAccess>>> pending = new ArrayList<>();
        PassivePregenCoordinator.LevelBridge bridge = new PassivePregenCoordinator.LevelBridge() {
            @Override public boolean isChunkAlreadyLoaded(String d, ServerLevel l, int x, int z) { return false; }
            @Override public int loadedChunkCount(String d, ServerLevel l) { return 0; }
            @Override
            public CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String d, ServerLevel l, int x, int z) {
                dispatchedDims.add(d);
                CompletableFuture<ChunkResult<ChunkAccess>> f = new CompletableFuture<>();
                pending.add(f);
                return f;
            }
        };

        PassivePregenCoordinator coord = new PassivePregenCoordinator(
                regionIndex, lockTable, yieldController, new PregenCheckpointStore(), bridge);
        coord.configureBounds(4, 2, 1, 64);

        coord.discoverDimensionsSync(
                List.of(
                        new DimensionDiscoveryService.DimensionInput("test:dim_a", dimAReg, 128),
                        new DimensionDiscoveryService.DimensionInput("test:dim_b", dimBReg, 128)
                ),
                null,
                null
        );
        coord.refillCandidatesSync();

        long t = 10_000_000_000L;

        // 1. Autosave window immediately yields with AUTOSAVE_WINDOW
        assertEquals(0, coord.tickWithInputs(t, 0, 5_000_000L, true, true, false, true));
        assertEquals(PassiveYieldController.YieldReason.AUTOSAVE_WINDOW, yieldController.lastReason());

        // 2. Single-tick MSPT spike (>=25ms) pauses AND triggers 5s TICK_SPIKE_BACKOFF
        assertEquals(0, coord.tickWithInputs(t + 50_000_000L, 0, 30_000_000L, true, true, false, false));
        assertEquals(PassiveYieldController.YieldReason.MSPT_PAUSE, yieldController.lastReason());
        assertEquals(0, coord.tickWithInputs(t + 1_000_000_000L, 0, 4_000_000L, true, true, false, false));
        assertEquals(PassiveYieldController.YieldReason.TICK_SPIKE_BACKOFF, yieldController.lastReason());

        // 3. After 5s backoff expires, stickiness stays on dim_a for DIM_STICKINESS_DISPATCHES (24) chunks, then rotates to dim_b
        long tAfterBackoff = t + 6_000_000_000L;
        for (int i = 0; i < PassivePregenCoordinator.DIM_STICKINESS_DISPATCHES; i++) {
            int n = coord.tickWithInputs(tAfterBackoff + i * 50_000_000L, 0, 5_000_000L, true, true, false, false);
            assertEquals(1, n);
            assertTrue(PassiveChunkContext.isPassiveOnlySession(),
                    "Idle passive pregen with chunks in-flight must enable passiveOnlySession for accurate gpuPassive attribution");
            pending.forEach(f -> f.complete(ChunkResult.of(null)));
            pending.clear();
            assertFalse(PassiveChunkContext.isPassiveOnlySession(),
                    "Completing all in-flight passive chunks must clear passiveOnlySession");
        }
        assertEquals(PassivePregenCoordinator.DIM_STICKINESS_DISPATCHES, dispatchedDims.size());
        assertTrue(dispatchedDims.stream().allMatch("test:dim_a"::equals),
                "First 24 dispatches must stick to dim_a to keep only 1 ChunkMap/region dirty");

        // 25th dispatch must rotate cleanly to dim_b!
        int next = coord.tickWithInputs(tAfterBackoff + 2_000_000_000L, 0, 5_000_000L, true, true, false, false);
        assertEquals(1, next);
        assertEquals("test:dim_b", dispatchedDims.get(PassivePregenCoordinator.DIM_STICKINESS_DISPATCHES));
        assertTrue(PassiveChunkContext.isPassiveOnlySession());

        // Live chunk request immediately clears passiveOnlySession!
        coord.onLiveChunkRequest("test:dim_b", 5, 5, tAfterBackoff + 2_050_000_000L);
        assertFalse(PassiveChunkContext.isPassiveOnlySession());

        pending.forEach(f -> f.complete(ChunkResult.of(null)));
        coord.shutdown();
    }

    @Test
    void passiveTicketLifecycleReleasesOnCompletionExceptionAndShutdown(@TempDir Path tempDir) throws IOException {
        Path dimReg = tempDir.resolve("dim").resolve("region");
        Files.createDirectories(dimReg);

        RegionBitmapIndex regionIndex = new RegionBitmapIndex();
        ChunkCoordLockTable lockTable = new ChunkCoordLockTable();
        PassiveYieldController yieldController = new PassiveYieldController();

        List<Long> acquiredTickets = new ArrayList<>();
        List<Long> releasedTickets = new ArrayList<>();
        List<CompletableFuture<ChunkResult<ChunkAccess>>> pending = new ArrayList<>();
        java.util.concurrent.atomic.AtomicInteger callNum = new java.util.concurrent.atomic.AtomicInteger();

        PassivePregenCoordinator.LevelBridge bridge = new PassivePregenCoordinator.LevelBridge() {
            @Override public boolean isChunkAlreadyLoaded(String d, ServerLevel l, int x, int z) { return false; }
            @Override public int loadedChunkCount(String d, ServerLevel l) { return 0; }
            @Override
            public CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String d, ServerLevel l, int x, int z) {
                int n = callNum.incrementAndGet();
                if (n == 2) {
                    // Synchronous failure inside requestFullChunk cleans up its own ticket before throwing
                    throw new IllegalStateException("simulated dispatch error");
                }
                acquiredTickets.add(ChunkPos.pack(x, z));
                CompletableFuture<ChunkResult<ChunkAccess>> f = new CompletableFuture<>();
                pending.add(f);
                return f;
            }
            @Override
            public void releaseFullChunkTicket(String d, ServerLevel l, int x, int z) {
                releasedTickets.add(ChunkPos.pack(x, z));
            }
        };

        PassivePregenCoordinator coord = new PassivePregenCoordinator(
                regionIndex, lockTable, yieldController, new PregenCheckpointStore(), bridge);
        coord.configureBounds(4, 4, 3, 64);
        coord.discoverDimensionsSync(
                List.of(new DimensionDiscoveryService.DimensionInput("test:ticket_dim", dimReg, 64)),
                null,
                null
        );
        coord.refillCandidatesSync();

        long t0 = 1_000_000_000L;
        int dispatched = coord.tickWithInputs(t0, 0, 5_000_000L, true, true, false);
        assertEquals(3, dispatched);
        assertEquals(2, acquiredTickets.size(), "Calls 1 and 3 hold active tickets; call 2 threw synchronously");
        assertEquals(2, coord.globalInFlight());
        assertEquals(1L, coord.tasks().get("test:ticket_dim").failed());

        // Complete first chunk -> releases exactly its ticket
        pending.get(0).complete(ChunkResult.of(null));
        assertEquals(1, releasedTickets.size());
        assertEquals(acquiredTickets.get(0), releasedTickets.get(0));
        assertEquals(1, coord.globalInFlight());

        // Shutdown while second chunk is still in-flight -> releases remaining ticket cleanly
        coord.shutdown();
        assertEquals(2, releasedTickets.size());
        assertEquals(acquiredTickets.get(1), releasedTickets.get(1));
        assertEquals(0, coord.globalInFlight());
        assertEquals(0, lockTable.activeLockCount());

        // Late completion after shutdown MUST NOT double-release or underflow counters
        pending.get(1).complete(ChunkResult.of(null));
        assertEquals(2, releasedTickets.size());
        assertEquals(0, coord.globalInFlight());
    }

    @Test
    void inFlightTimeoutWatchdogReapsStuckChunksReleasesTicketsAndTripsCircuitBreaker(@TempDir Path tempDir) throws IOException {
        Path stuckReg = tempDir.resolve("stuck").resolve("region");
        Path healthyReg = tempDir.resolve("healthy").resolve("region");
        Files.createDirectories(stuckReg);
        Files.createDirectories(healthyReg);

        RegionBitmapIndex regionIndex = new RegionBitmapIndex();
        ChunkCoordLockTable lockTable = new ChunkCoordLockTable();
        PassiveYieldController yieldController = new PassiveYieldController();

        List<Long> releasedTickets = new ArrayList<>();
        List<CompletableFuture<ChunkResult<ChunkAccess>>> neverCompleting = new ArrayList<>();

        PassivePregenCoordinator.LevelBridge bridge = new PassivePregenCoordinator.LevelBridge() {
            @Override public boolean isChunkAlreadyLoaded(String d, ServerLevel l, int x, int z) { return false; }
            @Override public int loadedChunkCount(String d, ServerLevel l) { return 0; }
            @Override
            public CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String d, ServerLevel l, int x, int z) {
                if ("the_bumblezone:the_bumblezone".equals(d)) {
                    CompletableFuture<ChunkResult<ChunkAccess>> hung = new CompletableFuture<>();
                    neverCompleting.add(hung);
                    return hung;
                }
                return CompletableFuture.completedFuture(ChunkResult.of(null));
            }
            @Override
            public void releaseFullChunkTicket(String d, ServerLevel l, int x, int z) {
                if ("the_bumblezone:the_bumblezone".equals(d)) {
                    releasedTickets.add(ChunkPos.pack(x, z));
                }
            }
        };

        PassivePregenCoordinator coord = new PassivePregenCoordinator(
                regionIndex, lockTable, yieldController, new PregenCheckpointStore(), bridge);
        assertEquals(java.util.concurrent.TimeUnit.SECONDS.toNanos(45), coord.inFlightTimeoutNanos(),
                "Default in-flight watchdog timeout must be 45 seconds");
        coord.configureBounds(1, 1, 1, 64);

        coord.discoverDimensionsSync(
                List.of(
                        new DimensionDiscoveryService.DimensionInput("the_bumblezone:the_bumblezone", stuckReg, 64),
                        new DimensionDiscoveryService.DimensionInput("minecraft:the_end", healthyReg, 64)
                ),
                null,
                null
        );
        coord.refillCandidatesSync();

        // Force sticky dimension onto the_bumblezone by starting with it first (alphabetically minecraft:the_end < the_bumblezone)
        // Remove the_end temporarily until we verify single-chunk timeout + yield reaping, then verify circuit breaker.
        PassivePregenCoordinator.PassiveDimTask endTask = coord.tasks().remove("minecraft:the_end");

        long t = 10_000_000_000L;
        // Dispatch chunk 0 -> future hangs forever
        assertEquals(1, coord.tickWithInputs(t, 0, 5_000_000L, true, true, false));
        assertEquals(1, coord.globalInFlight());
        assertEquals(1, lockTable.activeLockCount());
        assertEquals(0, releasedTickets.size());

        // At +44s (below 45s timeout), chunk is still in-flight
        assertEquals(0, coord.tickWithInputs(t + java.util.concurrent.TimeUnit.SECONDS.toNanos(44), 1, 5_000_000L, true, true, false));
        assertEquals(1, coord.globalInFlight());
        assertEquals(0, releasedTickets.size());

        // At +45s EVEN WHILE YIELDED (onlinePlayers=1), watchdog MUST reap the stuck chunk, release ticket & lock!
        assertEquals(0, coord.tickWithInputs(t + java.util.concurrent.TimeUnit.SECONDS.toNanos(45), 1, 5_000_000L, true, true, false));
        assertEquals(0, coord.globalInFlight());
        assertEquals(0, lockTable.activeLockCount());
        assertEquals(1, releasedTickets.size());
        assertEquals(1L, coord.tasks().get("the_bumblezone:the_bumblezone").failed());

        // Late completion of the timed-out future must be a safe no-op (no double release / negative counters)
        neverCompleting.get(0).complete(ChunkResult.of(null));
        assertEquals(0, coord.globalInFlight());
        assertEquals(1, releasedTickets.size());
        assertEquals(0L, coord.tasks().get("the_bumblezone:the_bumblezone").completed());

        // 7 more consecutive timeouts -> trips MAX_CONSECUTIVE_ERRORS_PER_DIM (8) circuit breaker, letting healthy dim run
        coord.tasks().put("minecraft:the_end", endTask);
        long step = java.util.concurrent.TimeUnit.SECONDS.toNanos(46);
        long now = t + java.util.concurrent.TimeUnit.SECONDS.toNanos(100);
        for (int i = 0; i < PassivePregenCoordinator.MAX_CONSECUTIVE_ERRORS_PER_DIM - 1; i++) {
            assertEquals(1, coord.tickWithInputs(now, 0, 5_000_000L, true, true, false));
            now += step;
            // Reap while yielded (hasTime=false -> no cooldown triggered)
            assertEquals(0, coord.tickWithInputs(now, 0, 5_000_000L, false, true, false));
            now += java.util.concurrent.TimeUnit.SECONDS.toNanos(1);
        }

        PassivePregenCoordinator.PassiveDimTask bz = coord.tasks().get("the_bumblezone:the_bumblezone");
        assertTrue(bz.pausedByError(), "Dimension with 8 consecutive in-flight timeouts must trip circuit breaker");
        assertEquals(PassivePregenCoordinator.MAX_CONSECUTIVE_ERRORS_PER_DIM, bz.failed());
        assertEquals(PassivePregenCoordinator.MAX_CONSECUTIVE_ERRORS_PER_DIM, releasedTickets.size());
        assertEquals(0, coord.globalInFlight());

        // Healthy dimension now proceeds cleanly
        assertEquals(1, coord.tickWithInputs(now + step, 0, 5_000_000L, true, true, false));
        assertTrue(endTask.completed() >= 1L);

        coord.shutdown();
    }

    @Test
    void refillIsNoOpWhenShuttingDown(@TempDir Path tempDir) throws IOException {
        Path regDir = tempDir.resolve("ow").resolve("region");
        Files.createDirectories(regDir);
        RegionBitmapIndex regionIndex = new RegionBitmapIndex();
        ChunkCoordLockTable lockTable = new ChunkCoordLockTable();
        PassiveYieldController yieldController = new PassiveYieldController();
        PassivePregenCoordinator.LevelBridge bridge = new PassivePregenCoordinator.LevelBridge() {
            @Override public boolean isChunkAlreadyLoaded(String d, ServerLevel l, int x, int z) { return false; }
            @Override public int loadedChunkCount(String d, ServerLevel l) { return 0; }
            @Override public CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String d, ServerLevel l, int x, int z) {
                return CompletableFuture.completedFuture(ChunkResult.of(null));
            }
        };
        PassivePregenCoordinator coord = new PassivePregenCoordinator(
                regionIndex, lockTable, yieldController, new PregenCheckpointStore(), bridge);
        coord.discoverDimensionsSync(
                List.of(new DimensionDiscoveryService.DimensionInput("minecraft:overworld", regDir, 64)),
                null, null);
        yieldController.setShuttingDown(true);
        coord.refillCandidatesSync();
        assertEquals(0, coord.tasks().get("minecraft:overworld").candidateSize.get(),
                "refillCandidatesSync must skip work immediately once shutting down");
        coord.shutdown();
        assertEquals(0, coord.tasks().size());
    }
}
