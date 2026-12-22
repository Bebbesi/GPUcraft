package com.oalgocraft.gpucraft.pregen;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.passive.ChunkCoordLockTable;
import com.oalgocraft.gpucraft.passive.NonBlockingChunkTickets;
import com.oalgocraft.gpucraft.passive.RegionBitmapIndex;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bounded multi-dimension manual pre-generation dispatcher into Minecraft's native asynchronous chunk pipeline.
 *
 * <p>Upgraded in v2.0 to share {@link ChunkCoordLockTable} and {@link RegionBitmapIndex} with Mode 2,
 * preventing duplicate chunk dispatches and cleanly marking newly completed chunks.
 */
public final class PregenScheduler {
    @FunctionalInterface
    public interface ChunkDispatcher {
        CompletableFuture<ChunkResult<ChunkAccess>> requestChunk(PregenJob job, int chunkX, int chunkZ);
    }

    private static final ChunkDispatcher NATIVE_DISPATCHER = (job, chunkX, chunkZ) -> {
        CompletableFuture<ChunkResult<ChunkAccess>> future =
                NonBlockingChunkTickets.requestFullChunkNonBlocking(
                        job.level(), chunkX, chunkZ, NonBlockingChunkTickets.MANUAL_PREGEN_TICKET);
        future.whenComplete((result, throwable) -> NonBlockingChunkTickets.releaseChunkTicket(
                job.level(), chunkX, chunkZ, NonBlockingChunkTickets.MANUAL_PREGEN_TICKET));
        return future;
    };

    private final ChunkDispatcher dispatcher;
    private final ChunkCoordLockTable lockTable;
    private final RegionBitmapIndex regionIndex;
    private final Map<String, PregenJob> jobs = new LinkedHashMap<>();
    private final AtomicInteger globalInFlight = new AtomicInteger();
    private volatile PregenConfig config = PregenConfig.DEFAULT;
    private volatile boolean paused;
    private int weightedSlotIndex;

    public PregenScheduler() {
        this(NATIVE_DISPATCHER, null, null);
    }

    public PregenScheduler(ChunkCoordLockTable lockTable, RegionBitmapIndex regionIndex) {
        this(NATIVE_DISPATCHER, lockTable, regionIndex);
    }

    /** Package-private constructor for unit tests with a mock {@link ChunkDispatcher}. */
    PregenScheduler(ChunkDispatcher dispatcher) {
        this(dispatcher, null, null);
    }

    PregenScheduler(ChunkDispatcher dispatcher, ChunkCoordLockTable lockTable, RegionBitmapIndex regionIndex) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.lockTable = lockTable;
        this.regionIndex = regionIndex;
    }

    public PregenConfig config() {
        return config;
    }

    public void configure(PregenConfig newConfig) {
        this.config = Objects.requireNonNull(newConfig, "newConfig");
    }

    public boolean isPaused() {
        return paused;
    }

    public void pause() {
        this.paused = true;
    }

    public void resume() {
        this.paused = false;
        for (PregenJob job : jobs.values()) {
            if (job.pausedByError()) {
                job.resumeFromError();
            }
        }
    }

    public boolean start(ServerLevel level, int radiusBlocks) {
        return start(level, radiusBlocks, PregenJob.MIN_PRIORITY);
    }

    public boolean start(ServerLevel level, int radiusBlocks, int priority) {
        String id = level.dimension().identifier().toString();
        return startJob(new PregenJob(level, id, radiusBlocks, priority));
    }

    /** Package-private entry point for unit testing without a live {@link ServerLevel}. */
    boolean startJob(PregenJob job) {
        PregenJob existing = jobs.get(job.dimensionId());
        if (existing != null && !existing.isComplete()) {
            return false;
        }
        jobs.put(job.dimensionId(), job);
        return true;
    }

    public int startAll(MinecraftServer server, int radiusBlocks) {
        int started = 0;
        for (ServerLevel level : server.getAllLevels()) {
            if (start(level, radiusBlocks)) {
                started++;
            }
        }
        return started;
    }

    public boolean stop(String dimensionId) {
        return jobs.remove(dimensionId) != null;
    }

    public int stopAll() {
        int stopped = jobs.size();
        jobs.clear();
        weightedSlotIndex = 0;
        return stopped;
    }

    public void shutdown() {
        paused = true;
        jobs.clear();
        weightedSlotIndex = 0;
    }

    public int activeJobCount() {
        return jobs.size();
    }

    public int globalInFlight() {
        return globalInFlight.get();
    }

    public PregenJob job(String dimensionId) {
        return jobs.get(dimensionId);
    }

    public void tick(MinecraftServer server, boolean hasTime) {
        tickWithTiming(server.getAverageTickTimeNanos(), hasTime);
    }

    /** Package-private timing entry point so tests can drive exact MSPT scenarios. */
    void tickWithTiming(long averageTickNanos, boolean hasTime) {
        if (paused || !hasTime || jobs.isEmpty()) {
            return;
        }

        PregenConfig cfg = this.config;
        if (averageTickNanos >= cfg.pauseTickNanos()) {
            return;
        }

        boolean throttled = averageTickNanos >= cfg.throttleTickNanos();
        int inFlightLimit = throttled ? 1 : cfg.maxInFlightGlobal();
        int dispatchBudget = throttled ? 1 : cfg.maxDispatchesPerTick();

        for (int dispatched = 0;
             dispatched < dispatchBudget && globalInFlight.get() < inFlightLimit;
             dispatched++) {
            PregenJob job = nextEligibleJob(cfg);
            if (job == null) {
                return;
            }

            ChunkSpiralCursor cursor = job.cursor();
            if (!cursor.hasNext()) {
                job.markExhausted();
                continue;
            }

            ChunkSpiralCursor.Coordinate coordinate = cursor.next();
            if (!cursor.hasNext()) {
                job.markExhausted();
            }
            dispatch(job, coordinate, cfg);
        }
    }

    private PregenJob nextEligibleJob(PregenConfig cfg) {
        if (jobs.isEmpty()) {
            return null;
        }
        List<PregenJob> weighted = new ArrayList<>();
        for (PregenJob job : jobs.values()) {
            if (!job.exhausted() && !job.pausedByError() && job.inFlight() < cfg.maxInFlightPerDimension()) {
                for (int w = 0; w < job.priority(); w++) {
                    weighted.add(job);
                }
            }
        }
        if (weighted.isEmpty()) {
            return null;
        }
        int index = Math.floorMod(weightedSlotIndex++, weighted.size());
        return weighted.get(index);
    }

    private void dispatch(PregenJob job, ChunkSpiralCursor.Coordinate coordinate, PregenConfig cfg) {
        long packed = ChunkPos.pack(coordinate.x(), coordinate.z());
        boolean acquiredLock = lockTable != null && lockTable.tryAcquirePassive(job.dimensionId(), packed);

        job.inFlightCounter().incrementAndGet();
        job.submitted();
        globalInFlight.incrementAndGet();

        try {
            CompletableFuture<ChunkResult<ChunkAccess>> future =
                    dispatcher.requestChunk(job, coordinate.x(), coordinate.z());

            future.whenComplete((result, throwable) -> {
                try {
                    if (throwable != null) {
                        job.failed(throwable.toString(), cfg.maxConsecutiveErrorsPerJob());
                    } else if (result == null || !result.isSuccess()) {
                        job.failed(result == null ? "empty chunk result" : result.getError(),
                                cfg.maxConsecutiveErrorsPerJob());
                    } else {
                        job.completed();
                        if (regionIndex != null) {
                            regionIndex.markGenerated(job.dimensionId(), coordinate.x(), coordinate.z());
                        }
                    }
                } finally {
                    if (acquiredLock) {
                        lockTable.release(job.dimensionId(), packed);
                    }
                    job.inFlightCounter().decrementAndGet();
                    globalInFlight.decrementAndGet();
                }
            });
        } catch (RuntimeException exception) {
            job.failed(exception.toString(), cfg.maxConsecutiveErrorsPerJob());
            if (acquiredLock) {
                lockTable.release(job.dimensionId(), packed);
            }
            job.inFlightCounter().decrementAndGet();
            globalInFlight.decrementAndGet();
            GpuCraft.LOG.error("Could not request chunk in {}", job.dimensionId(), exception);
        }
    }

    public List<String> statusLines() {
        PregenConfig cfg = this.config;
        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ROOT,
                "GPUCraft manual pre-generation (%s): %d dimension job(s), %d/%d in flight, %d/dim, %d/tick, throttle=%.1fms, pause=%.1fms",
                paused ? "PAUSED" : "ACTIVE",
                jobs.size(),
                globalInFlight.get(),
                cfg.maxInFlightGlobal(),
                cfg.maxInFlightPerDimension(),
                cfg.maxDispatchesPerTick(),
                cfg.throttleMspt(),
                cfg.pauseMspt()));
        for (PregenJob job : jobs.values()) {
            lines.add("  " + job.statusLine());
            if (!job.lastError().isBlank()) {
                lines.add("    last error: " + job.lastError());
            }
        }
        lines.add(GpuCraft.TERRAIN_ENGINE.statusLine());
        return lines;
    }
}
