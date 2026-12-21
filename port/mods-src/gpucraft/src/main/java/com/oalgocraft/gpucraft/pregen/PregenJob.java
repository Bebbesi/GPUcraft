package com.oalgocraft.gpucraft.pregen;

import net.minecraft.server.level.ServerLevel;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** One dimension's bounded pre-generation job. */
public final class PregenJob {
    public static final int MIN_RADIUS_BLOCKS = 16;
    public static final int MAX_RADIUS_BLOCKS = 32768;
    public static final int MIN_PRIORITY = 1;
    public static final int MAX_PRIORITY = 10;

    private final ServerLevel level;
    private final String dimensionId;
    private final int radiusBlocks;
    private final int radiusChunks;
    private final int priority;
    private final ChunkSpiralCursor cursor;
    private final long startedAtNanos;
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger consecutiveErrors = new AtomicInteger();
    private final AtomicLong submitted = new AtomicLong();
    private final AtomicLong completed = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();
    private volatile boolean exhausted;
    private volatile boolean pausedByError;
    private volatile String lastError = "";

    public PregenJob(ServerLevel level, int radiusBlocks) {
        this(level, radiusBlocks, MIN_PRIORITY);
    }

    public PregenJob(ServerLevel level, int radiusBlocks, int priority) {
        this(level, level.dimension().identifier().toString(), radiusBlocks, priority);
    }

    /** Package-private constructor for unit tests without a live {@link ServerLevel}. */
    PregenJob(ServerLevel level, String dimensionId, int radiusBlocks, int priority) {
        if (radiusBlocks < MIN_RADIUS_BLOCKS || radiusBlocks > MAX_RADIUS_BLOCKS) {
            throw new IllegalArgumentException("radiusBlocks must be between " + MIN_RADIUS_BLOCKS + " and " + MAX_RADIUS_BLOCKS);
        }
        if (priority < MIN_PRIORITY || priority > MAX_PRIORITY) {
            throw new IllegalArgumentException("priority must be between " + MIN_PRIORITY + " and " + MAX_PRIORITY);
        }
        this.level = level;
        this.dimensionId = dimensionId;
        this.radiusBlocks = radiusBlocks;
        this.radiusChunks = (radiusBlocks + 15) / 16;
        this.priority = priority;
        this.cursor = new ChunkSpiralCursor(radiusChunks);
        this.startedAtNanos = System.nanoTime();
    }

    public ServerLevel level() { return level; }
    public String dimensionId() { return dimensionId; }
    public int radiusBlocks() { return radiusBlocks; }
    public int radiusChunks() { return radiusChunks; }
    public int priority() { return priority; }
    public ChunkSpiralCursor cursor() { return cursor; }
    public AtomicInteger inFlightCounter() { return inFlight; }

    public void submitted() { submitted.incrementAndGet(); }

    public void completed() {
        completed.incrementAndGet();
        consecutiveErrors.set(0);
    }

    public void failed(String error) {
        failed(error, Integer.MAX_VALUE);
    }

    public void failed(String error, int maxConsecutiveErrors) {
        failed.incrementAndGet();
        lastError = error == null ? "unknown chunk generation failure" : error;
        if (consecutiveErrors.incrementAndGet() >= maxConsecutiveErrors) {
            pausedByError = true;
        }
    }

    public void resumeFromError() {
        consecutiveErrors.set(0);
        pausedByError = false;
    }

    public long submittedCount() { return submitted.get(); }
    public long completedCount() { return completed.get(); }
    public long failedCount() { return failed.get(); }
    public int inFlight() { return inFlight.get(); }
    public int consecutiveErrors() { return consecutiveErrors.get(); }
    public boolean exhausted() { return exhausted; }
    public boolean pausedByError() { return pausedByError; }
    public void markExhausted() { exhausted = true; }
    public boolean isComplete() { return exhausted && inFlight() == 0; }
    public String lastError() { return lastError; }
    public long totalChunks() { return cursor.total(); }

    public double chunksPerSecond() {
        long elapsedNanos = Math.max(1L, System.nanoTime() - startedAtNanos);
        return completedCount() / (elapsedNanos / 1_000_000_000.0);
    }

    public String statusLine() {
        String state = isComplete() ? "complete"
                : pausedByError ? "paused-error"
                : exhausted ? "draining"
                : "running";
        return String.format(Locale.ROOT,
                "%s [p=%d]: %d/%d ready (%.1f ch/s), %d failed, %d in flight (%s)",
                dimensionId, priority, completedCount(), totalChunks(),
                chunksPerSecond(), failedCount(), inFlight(), state);
    }
}
