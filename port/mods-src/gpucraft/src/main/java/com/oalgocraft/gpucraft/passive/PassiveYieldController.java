package com.oalgocraft.gpucraft.passive;

import com.oalgocraft.gpucraft.config.GpuCraftConfig;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Evaluates Mode 2 (Passive GPU-Only Pre-Generator) yield, throttle, and resource safety gates in O(1)
 * on the server tick thread.
 */
public final class PassiveYieldController {
    public enum YieldReason {
        NONE,
        DISABLED,
        SHUTTING_DOWN,
        MANUALLY_PAUSED,
        PLAYERS_ONLINE,
        ACTIVE_BURST,
        NO_TICK_TIME,
        MSPT_PAUSE,
        HEAP_PRESSURE,
        DISK_LOW,
        VRAM_PRESSURE,
        GPU_UNAVAILABLE
    }

    public record Decision(YieldReason reason, boolean throttled) {
        public boolean canDispatch() {
            return reason == YieldReason.NONE;
        }
    }

    private volatile boolean enabled = true;
    private volatile boolean manuallyPaused;
    private volatile boolean shuttingDown;
    private volatile boolean requireGpu = true;
    private volatile boolean yieldWhenPlayersOnline = true;
    private volatile boolean yieldOnActiveBurst = true;
    private volatile int activeBurstThresholdPerSec = 4;
    private volatile long yieldCooldownNanos = 15_000_000_000L;
    private volatile double throttleMspt = 18.0;
    private volatile double pauseMspt = 25.0;
    private volatile double maxHeapFraction = 0.82;
    private volatile long minFreeDiskBytes = 10L * 1024L * 1024L * 1024L;

    // Rolling 1-second live chunk load counter (lock-free)
    private final AtomicLong liveWindowStartNanos = new AtomicLong(System.nanoTime());
    private final AtomicInteger liveWindowCount = new AtomicInteger();
    private final AtomicLong cooldownUntilNanos = new AtomicLong();

    // Tick duration & resource gauges
    private volatile long tickStartNanos;
    private volatile double lastTickMs;
    private volatile double lastHeapFraction;
    private volatile long lastUsableDiskBytes = Long.MAX_VALUE;
    private volatile YieldReason lastReason = YieldReason.NONE;
    private int heapSampleCounter;

    public void applyConfig() {
        this.enabled = GpuCraftConfig.passiveEnabled();
        this.requireGpu = GpuCraftConfig.passiveRequireGpu();
        this.yieldWhenPlayersOnline = GpuCraftConfig.passiveYieldWhenPlayersOnline();
        this.yieldOnActiveBurst = GpuCraftConfig.passiveYieldOnActiveBurst();
        this.activeBurstThresholdPerSec = GpuCraftConfig.passiveActiveBurstThreshold();
        this.yieldCooldownNanos = GpuCraftConfig.passiveYieldCooldownSec() * 1_000_000_000L;
        this.throttleMspt = GpuCraftConfig.passiveThrottleMspt();
        this.pauseMspt = Math.max(this.throttleMspt, GpuCraftConfig.passivePauseMspt());
        this.maxHeapFraction = GpuCraftConfig.passiveMaxHeapFraction();
        this.minFreeDiskBytes = GpuCraftConfig.passiveMinFreeDiskGb() * 1024L * 1024L * 1024L;
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isManuallyPaused() { return manuallyPaused; }
    public void setManuallyPaused(boolean paused) { this.manuallyPaused = paused; }

    public void setShuttingDown(boolean shuttingDown) { this.shuttingDown = shuttingDown; }
    public boolean isShuttingDown() { return shuttingDown; }

    public void setRequireGpu(boolean requireGpu) { this.requireGpu = requireGpu; }
    public boolean requireGpu() { return requireGpu; }

    public void setYieldWhenPlayersOnline(boolean yield) { this.yieldWhenPlayersOnline = yield; }
    public boolean yieldWhenPlayersOnline() { return yieldWhenPlayersOnline; }

    public void setYieldOnActiveBurst(boolean yield) { this.yieldOnActiveBurst = yield; }
    public void setActiveBurstThresholdPerSec(int threshold) { this.activeBurstThresholdPerSec = Math.max(1, threshold); }
    public void setYieldCooldownSeconds(int seconds) { this.yieldCooldownNanos = Math.max(0, seconds) * 1_000_000_000L; }
    public void setMsptBudgets(double throttleMs, double pauseMs) {
        this.throttleMspt = Math.max(1.0, throttleMs);
        this.pauseMspt = Math.max(this.throttleMspt, pauseMs);
    }
    public void setMaxHeapFraction(double frac) { this.maxHeapFraction = frac; }
    public void setMinFreeDiskBytes(long bytes) { this.minFreeDiskBytes = bytes; }
    public void updateUsableDiskBytes(long bytes) { this.lastUsableDiskBytes = bytes; }

    public void refreshDiskSpaceAsyncSafe(Path worldDir) {
        if (worldDir != null) {
            try {
                long usable = worldDir.toFile().getUsableSpace();
                if (usable > 0L) {
                    this.lastUsableDiskBytes = usable;
                }
            } catch (RuntimeException ignored) {
            }
        }
    }

    public void onTickPre() {
        tickStartNanos = System.nanoTime();
    }

    public void onTickPost() {
        long start = tickStartNanos;
        if (start > 0L) {
            lastTickMs = (System.nanoTime() - start) / 1_000_000.0;
        }
        if (++heapSampleCounter >= 20) {
            heapSampleCounter = 0;
            Runtime rt = Runtime.getRuntime();
            long max = rt.maxMemory();
            if (max > 0L) {
                lastHeapFraction = (double) (rt.totalMemory() - rt.freeMemory()) / (double) max;
            }
        }
    }

    /**
     * Records a live (non-passive) chunk request or load. Trips instant cooldown if rolling
     * 1-second rate reaches {@link #activeBurstThresholdPerSec}.
     */
    public void notifyLiveChunkActivity(long nowNanos) {
        if (!yieldOnActiveBurst) {
            return;
        }
        long winStart = liveWindowStartNanos.get();
        if (nowNanos - winStart >= 1_000_000_000L) {
            if (liveWindowStartNanos.compareAndSet(winStart, nowNanos)) {
                liveWindowCount.set(1);
                return;
            }
        }
        int count = liveWindowCount.incrementAndGet();
        if (count >= activeBurstThresholdPerSec) {
            triggerCooldown(nowNanos);
        }
    }

    public void notifyLiveChunkActivity() {
        notifyLiveChunkActivity(System.nanoTime());
    }

    /** Immediately triggers yield cooldown (e.g., when a live load collides with a passive chunk). */
    public void triggerCooldown(long nowNanos) {
        long target = nowNanos + yieldCooldownNanos;
        long prev = cooldownUntilNanos.get();
        while (target > prev && !cooldownUntilNanos.compareAndSet(prev, target)) {
            prev = cooldownUntilNanos.get();
        }
    }

    public Decision evaluate(
            long nowNanos,
            int onlinePlayerCount,
            long averageTickNanos,
            boolean hasTime,
            boolean gpuAvailable,
            boolean vramPressure
    ) {
        if (shuttingDown) {
            return record(YieldReason.SHUTTING_DOWN, false);
        }
        if (!enabled) {
            return record(YieldReason.DISABLED, false);
        }
        if (manuallyPaused) {
            return record(YieldReason.MANUALLY_PAUSED, false);
        }
        if (yieldWhenPlayersOnline && onlinePlayerCount > 0) {
            triggerCooldown(nowNanos);
            return record(YieldReason.PLAYERS_ONLINE, false);
        }
        if (yieldOnActiveBurst && nowNanos < cooldownUntilNanos.get()) {
            return record(YieldReason.ACTIVE_BURST, false);
        }
        if (vramPressure) {
            return record(YieldReason.VRAM_PRESSURE, false);
        }
        if (requireGpu && !gpuAvailable) {
            return record(YieldReason.GPU_UNAVAILABLE, false);
        }
        if (!hasTime) {
            return record(YieldReason.NO_TICK_TIME, false);
        }
        double avgMs = averageTickNanos / 1_000_000.0;
        double effectiveMs = Math.max(avgMs, lastTickMs);
        if (effectiveMs >= pauseMspt) {
            return record(YieldReason.MSPT_PAUSE, false);
        }
        if (lastHeapFraction > maxHeapFraction) {
            return record(YieldReason.HEAP_PRESSURE, false);
        }
        if (lastUsableDiskBytes < minFreeDiskBytes) {
            return record(YieldReason.DISK_LOW, false);
        }
        boolean throttled = effectiveMs >= throttleMspt;
        return record(YieldReason.NONE, throttled);
    }

    private Decision record(YieldReason reason, boolean throttled) {
        this.lastReason = reason;
        return new Decision(reason, throttled);
    }

    public YieldReason lastReason() { return lastReason; }
    public double lastTickMs() { return lastTickMs; }
    public double lastHeapFraction() { return lastHeapFraction; }
    public long lastUsableDiskGb() {
        return lastUsableDiskBytes == Long.MAX_VALUE ? -1L : lastUsableDiskBytes / (1024L * 1024L * 1024L);
    }
    public long cooldownRemainingSec(long nowNanos) {
        long rem = cooldownUntilNanos.get() - nowNanos;
        return rem > 0L ? (rem + 999_999_999L) / 1_000_000_000L : 0L;
    }
}
