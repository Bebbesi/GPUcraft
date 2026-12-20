package com.oalgocraft.gpucraft.pregen;

import net.minecraft.server.level.ServerLevel;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** One dimension's bounded pre-generation job. */
public final class PregenJob {
    private final ServerLevel level;
    private final String dimensionId;
    private final int radiusBlocks;
    private final int radiusChunks;
    private final ChunkSpiralCursor cursor;
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicLong submitted = new AtomicLong();
    private final AtomicLong completed = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();
    private volatile boolean exhausted;
    private volatile String lastError = "";

    public PregenJob(ServerLevel level, int radiusBlocks) {
        if (radiusBlocks < 16 || radiusBlocks > 32768) {
            throw new IllegalArgumentException("radiusBlocks must be between 16 and 32768");
        }
        this.level = level;
        this.dimensionId = level.dimension().location().toString();
        this.radiusBlocks = radiusBlocks;
        this.radiusChunks = (radiusBlocks + 15) / 16;
        this.cursor = new ChunkSpiralCursor(radiusChunks);
    }

    public ServerLevel level() { return level; }
    public String dimensionId() { return dimensionId; }
    public int radiusBlocks() { return radiusBlocks; }
    public int radiusChunks() { return radiusChunks; }
    public ChunkSpiralCursor cursor() { return cursor; }
    public AtomicInteger inFlightCounter() { return inFlight; }

    public void submitted() { submitted.incrementAndGet(); }
    public void completed() { completed.incrementAndGet(); }

    public void failed(String error) {
        failed.incrementAndGet();
        lastError = error == null ? "unknown chunk generation failure" : error;
    }

    public long submittedCount() { return submitted.get(); }
    public long completedCount() { return completed.get(); }
    public long failedCount() { return failed.get(); }
    public int inFlight() { return inFlight.get(); }
    public boolean exhausted() { return exhausted; }
    public void markExhausted() { exhausted = true; }
    public boolean isComplete() { return exhausted && inFlight() == 0; }
    public String lastError() { return lastError; }
    public long totalChunks() { return cursor.total(); }

    public String statusLine() {
        return dimensionId + ": " + completedCount() + "/" + totalChunks()
                + " ready, " + failedCount() + " failed, " + inFlight() + " in flight"
                + (isComplete() ? " (complete)" : exhausted ? " (draining)" : " (running)");
    }
}
