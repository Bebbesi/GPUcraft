package com.oalgocraft.gpucraft.pregen;

import com.oalgocraft.gpucraft.GpuCraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bounded dispatcher into Minecraft's native asynchronous chunk pipeline.
 * World access and requests happen on the server thread; callbacks only update counters.
 */
public final class PregenScheduler {
    private static final int MAX_IN_FLIGHT = 4;
    private static final int MAX_IN_FLIGHT_PER_DIMENSION = 1;
    private static final int MAX_DISPATCHES_PER_TICK = 2;
    private static final long THROTTLE_TICK_NANOS = 30_000_000L;
    private static final long PAUSE_TICK_NANOS = 40_000_000L;

    private final Map<String, PregenJob> jobs = new LinkedHashMap<>();
    private final AtomicInteger globalInFlight = new AtomicInteger();
    private int roundRobinIndex;

    public boolean start(ServerLevel level, int radiusBlocks) {
        String id = level.dimension().location().toString();
        PregenJob existing = jobs.get(id);
        if (existing != null && !existing.isComplete()) {
            return false;
        }
        jobs.put(id, new PregenJob(level, radiusBlocks));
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
        roundRobinIndex = 0;
        return stopped;
    }

    public void tick(MinecraftServer server, boolean hasTime) {
        if (!hasTime || jobs.isEmpty()) {
            return;
        }

        long averageTickNanos = server.getAverageTickTimeNanos();
        if (averageTickNanos >= PAUSE_TICK_NANOS) {
            return;
        }

        int inFlightLimit = averageTickNanos >= THROTTLE_TICK_NANOS ? 1 : MAX_IN_FLIGHT;
        int dispatchBudget = averageTickNanos >= THROTTLE_TICK_NANOS ? 1 : MAX_DISPATCHES_PER_TICK;

        for (int dispatched = 0;
             dispatched < dispatchBudget && globalInFlight.get() < inFlightLimit;
             dispatched++) {
            PregenJob job = nextEligibleJob();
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
            dispatch(job, coordinate);
        }
    }

    private PregenJob nextEligibleJob() {
        List<PregenJob> snapshot = new ArrayList<>(jobs.values());
        if (snapshot.isEmpty()) {
            return null;
        }

        for (int checked = 0; checked < snapshot.size(); checked++) {
            int index = Math.floorMod(roundRobinIndex++, snapshot.size());
            PregenJob job = snapshot.get(index);
            if (!job.exhausted() && job.inFlight() < MAX_IN_FLIGHT_PER_DIMENSION) {
                return job;
            }
        }
        return null;
    }

    private void dispatch(PregenJob job, ChunkSpiralCursor.Coordinate coordinate) {
        job.inFlightCounter().incrementAndGet();
        job.submitted();
        globalInFlight.incrementAndGet();

        try {
            CompletableFuture<ChunkResult<ChunkAccess>> future = job.level()
                    .getChunkSource()
                    .getChunkFuture(coordinate.x(), coordinate.z(), ChunkStatus.FULL, true);

            future.whenComplete((result, throwable) -> {
                try {
                    if (throwable != null) {
                        job.failed(throwable.toString());
                    } else if (result == null || !result.isSuccess()) {
                        job.failed(result == null ? "empty chunk result" : result.getError());
                    } else {
                        job.completed();
                    }
                } finally {
                    job.inFlightCounter().decrementAndGet();
                    globalInFlight.decrementAndGet();
                }
            });
        } catch (RuntimeException exception) {
            job.failed(exception.toString());
            job.inFlightCounter().decrementAndGet();
            globalInFlight.decrementAndGet();
            GpuCraft.LOG.error("Could not request chunk in {}", job.dimensionId(), exception);
        }
    }

    public List<String> statusLines() {
        List<String> lines = new ArrayList<>();
        lines.add("GPUCraft pre-generation: " + jobs.size() + " dimension job(s), "
                + globalInFlight.get() + " request(s) in flight.");
        for (PregenJob job : jobs.values()) {
            lines.add(job.statusLine());
            if (!job.lastError().isBlank()) {
                lines.add("  last error: " + job.lastError());
            }
        }
        return lines;
    }
}
