package com.oalgocraft.gpucraft.gpu;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.config.GpuCraftConfig;
import com.oalgocraft.gpucraft.passive.PassiveChunkContext;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.synth.Noise;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Mode 1 (Active Hybrid CPU + GPU Unison) & Mode 2 (Passive GPU-Preferred) compute dispatcher.
 *
 * <p>Key design invariants:
 * <ul>
 *   <li>0-wait lock-free CAS stream slot acquisition in Mode 1: busy GPU immediately returns
 *       {@code ERR_GPU_BUSY} so calling {@code worldgen-worker} CPU threads execute in true unison.</li>
 *   <li>Zero main-thread stalls: server tick thread never blocks on GPU sync unless explicitly allowed.</li>
 *   <li>Weak-keyed persistent GPU descriptor & biome-tree handle caches (0 H2D static noise copies).</li>
 *   <li>{@link DensityBufferAccess} zero-skip fast path passes {@code accumulate=false} (0 H2D buffer copy).</li>
 *   <li>Strict VRAM cap & host free-VRAM reserve watchdog protecting host AI workloads.</li>
 *   <li>Transient VRAM/busy fallbacks NEVER trip the permanent hardware circuit breaker.</li>
 * </ul>
 */
public final class HybridUnisonDispatcher {
    public enum Mode {
        AUTO,
        GPU_PREFERRED,
        CPU_ONLY
    }

    /** Native dispatch seam for unit-testing Mode 1 unison, VRAM caps, and circuit breaking. */
    public interface NativeBackend {
        boolean isAvailable();

        int configure(int streamCount, long vramBudgetBytes, long minFreeReserveBytes, long pinnedCapBytes);

        CudaNative.VramStats getVramStats();

        int trimIdleBuffers();

        int registerDescriptor(NoiseDescriptor descriptor);

        int registerBiomeTree(BiomeTreeExtractor.FlatBiomeTree<?> tree);

        void evictHandle(int handle);

        void clearCaches();

        int evalHandleVolume(
                int handle,
                NoiseDescriptor descriptor,
                DensityVolume volume,
                double xzScale,
                double yScale,
                float amplitude,
                float[] outBuffer,
                boolean accumulate,
                boolean nonBlocking,
                int waitMs
        );

        int evalHandleVolumeBatch(
                int handle,
                int batchCount,
                int[] taskInts,
                double[] taskScales,
                float[] taskAmps,
                float[] packedOut,
                int totalOutFloats,
                boolean accumulate,
                int waitMs
        );

        int evalBiomeRTree(
                int treeHandle,
                float[] temp, float[] hum, float[] cont,
                float[] eros, float[] depth, float[] weird,
                int count,
                int[] outLeafIdx,
                boolean nonBlocking,
                int waitMs
        );

        String lastError();

        void shutdown();
    }

    public static final NativeBackend CUDA_NATIVE_BACKEND = new NativeBackend() {
        @Override
        public boolean isAvailable() {
            return CudaNative.isLoaded();
        }

        @Override
        public int configure(int streamCount, long vramBudgetBytes, long minFreeReserveBytes, long pinnedCapBytes) {
            return CudaNative.configure(streamCount, vramBudgetBytes, minFreeReserveBytes, pinnedCapBytes);
        }

        @Override
        public CudaNative.VramStats getVramStats() {
            return CudaNative.getVramStats();
        }

        @Override
        public int trimIdleBuffers() {
            return CudaNative.trimIdleBuffers();
        }

        @Override
        public int registerDescriptor(NoiseDescriptor descriptor) {
            return switch (descriptor) {
                case NoiseDescriptor.Perlin p -> CudaNative.registerPerlin(
                        p.perms(), p.offsetX(), p.offsetY(), p.offsetZ());
                case NoiseDescriptor.SmearedPerlin s -> CudaNative.registerSmearedPerlin(
                        s.perms(), s.offsetX(), s.offsetY(), s.offsetZ(), s.fudgeYScale());
                case NoiseDescriptor.PerlinStack st -> CudaNative.registerNoiseStack(
                        st.layerCount(), st.permsFlat(),
                        st.offsetXs(), st.offsetYs(), st.offsetZs(),
                        st.frequencies(), st.layerAmplitudes());
                case NoiseDescriptor.SmearedPerlinStack sst -> CudaNative.registerSmearedNoiseStack(
                        sst.layerCount(), sst.permsFlat(),
                        sst.offsetXs(), sst.offsetYs(), sst.offsetZs(),
                        sst.fudgeYScales(), sst.frequencies(), sst.layerAmplitudes());
            };
        }

        @Override
        public int registerBiomeTree(BiomeTreeExtractor.FlatBiomeTree<?> tree) {
            return CudaNative.registerBiomeTree(
                    tree.nodeCount(), tree.firstChild(), tree.childCount(), tree.paramMin7(), tree.paramMax7());
        }

        @Override
        public void evictHandle(int handle) {
            CudaNative.evictHandle(handle);
        }

        @Override
        public void clearCaches() {
            CudaNative.clearCaches();
        }

        @Override
        public int evalHandleVolume(
                int handle,
                NoiseDescriptor descriptor,
                DensityVolume volume,
                double xzScale,
                double yScale,
                float amplitude,
                float[] outBuffer,
                boolean accumulate,
                boolean nonBlocking,
                int waitMs
        ) {
            return CudaNative.evalHandleVolume(
                    handle,
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    xzScale, yScale, amplitude,
                    outBuffer, accumulate, nonBlocking, waitMs);
        }

        @Override
        public int evalHandleVolumeBatch(
                int handle, int batchCount,
                int[] taskInts, double[] taskScales, float[] taskAmps,
                float[] packedOut, int totalOutFloats,
                boolean accumulate, int waitMs
        ) {
            return CudaNative.evalHandleVolumeBatch(
                    handle, batchCount, taskInts, taskScales, taskAmps,
                    packedOut, totalOutFloats, accumulate, waitMs);
        }

        @Override
        public int evalBiomeRTree(
                int treeHandle,
                float[] temp, float[] hum, float[] cont,
                float[] eros, float[] depth, float[] weird,
                int count, int[] outLeafIdx,
                boolean nonBlocking, int waitMs
        ) {
            return CudaNative.evalBiomeRTree(
                    treeHandle, temp, hum, cont, eros, depth, weird,
                    count, outLeafIdx, nonBlocking, waitMs);
        }

        @Override
        public String lastError() {
            return CudaNative.getLastError();
        }

        @Override
        public void shutdown() {
            CudaNative.shutdown();
        }
    };

    private static final class CachedNoiseEntry {
        final NoiseDescriptor descriptor; // null if unsupported modded noise
        volatile int handle; // <= 0 if not registered yet

        CachedNoiseEntry(NoiseDescriptor descriptor) {
            this.descriptor = descriptor;
        }
    }

    private static final class CachedBiomeEntry {
        final BiomeTreeExtractor.FlatBiomeTree<Holder<Biome>> tree;
        volatile int handle;

        CachedBiomeEntry(BiomeTreeExtractor.FlatBiomeTree<Holder<Biome>> tree) {
            this.tree = tree;
        }
    }

    private static final class ThreadMru {
        Noise lastNoise;
        CachedNoiseEntry lastEntry;
    }

    public static final int DEFAULT_MIN_VOLUME_CELLS = 512;
    public static final int DEFAULT_MIN_WORK_UNITS = 4096;
    static final int MAX_CONSECUTIVE_GPU_FAILURES = 3;

    private final NativeBackend backend;
    private final PassiveGpuBatcher passiveBatcher;

    private volatile Mode mode = Mode.AUTO;
    private volatile boolean gpuCertified;
    private volatile boolean gpuBiomesCertified;
    private volatile boolean gpuBiomesFaster = true;
    private volatile boolean vramPressurePaused;
    private volatile boolean wgaccelDeferred;
    private volatile boolean biolithBypass;
    private volatile boolean allowGpuOnMainThread;
    private volatile boolean overflowToCpuImmediately = true;
    private volatile boolean passiveBatchingEnabled = true;
    private volatile boolean enableGpuBiomes = true;
    private volatile int streamCount = 16;
    private volatile int vramBudgetMb = 512;
    private volatile int minFreeVramReserveMb = 1536;
    private volatile int pinnedHostCapMb = 128;
    private volatile int minVolumeCells = DEFAULT_MIN_VOLUME_CELLS;
    private volatile int minWorkUnits = DEFAULT_MIN_WORK_UNITS;
    private volatile int passiveMinWorkUnits = 1024;
    private volatile int passiveSlotWaitMs = 2;
    private volatile int passiveBatchWindowMicros = 400;
    private volatile int telemetryLogIntervalSec = 60;
    private volatile Thread serverMainThread;
    private volatile String lastFailure = "";

    // Weak-keyed caches so reloaded dimensions never leak Noise/ParameterList objects
    private final Map<Noise, CachedNoiseEntry> noiseCache = Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Climate.ParameterList<Holder<Biome>>, CachedBiomeEntry> biomeCache =
            Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Object, CachedBiomeEntry> rtreeBiomeCache =
            Collections.synchronizedMap(new WeakHashMap<>());
    private final ThreadLocal<ThreadMru> threadMru = ThreadLocal.withInitial(ThreadMru::new);
    private final ThreadLocal<Boolean> bypassHook = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private final AtomicInteger consecutiveGpuFailures = new AtomicInteger();
    private final AtomicLong gpuActiveDispatches = new AtomicLong();
    private final AtomicLong gpuPassiveDispatches = new AtomicLong();
    private final AtomicLong gpuBiomeDispatches = new AtomicLong();
    private final AtomicLong gpuCellsEvaluated = new AtomicLong();
    private final AtomicLong zeroSkipHits = new AtomicLong();
    private final AtomicLong cpuUnisonOverflows = new AtomicLong();
    private final AtomicLong cpuBelowThreshold = new AtomicLong();
    private final AtomicLong cpuVramFallbacks = new AtomicLong();
    private final AtomicLong cpuUnsupportedFallbacks = new AtomicLong();
    private final AtomicLong cpuOtherFallbacks = new AtomicLong();
    private final AtomicLong lastTelemetryLogNanos = new AtomicLong();

    // EWMA timing telemetry (nanoseconds per work unit, scaled by 1024 fixed-point)
    private final AtomicLong ewmaGpuNsPer1kUnits = new AtomicLong();
    private final AtomicLong ewmaCpuNsPer1kUnits = new AtomicLong();

    private ScheduledExecutorService vramWatchdog;

    public HybridUnisonDispatcher(NativeBackend backend) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.passiveBatcher = new PassiveGpuBatcher(
                this.backend::evalHandleVolumeBatch,
                (h, desc, vol, xz, y, amp, out, acc, w) ->
                        this.backend.evalHandleVolume(h, desc, vol, xz, y, amp, out, acc, false, w)
        );
    }

    public NativeBackend backend() {
        return backend;
    }

    public PassiveGpuBatcher passiveBatcher() {
        return passiveBatcher;
    }

    public void applyConfig() {
        String modeStr = GpuCraftConfig.gpuMode();
        this.mode = switch (modeStr) {
            case "CPU_ONLY", "CPU" -> Mode.CPU_ONLY;
            case "GPU_PREFERRED" -> Mode.GPU_PREFERRED;
            default -> Mode.AUTO;
        };
        this.streamCount = GpuCraftConfig.streamCount();
        this.vramBudgetMb = GpuCraftConfig.vramBudgetMb();
        this.minFreeVramReserveMb = GpuCraftConfig.minFreeVramReserveMb();
        this.pinnedHostCapMb = GpuCraftConfig.pinnedHostCapMb();
        this.minVolumeCells = GpuCraftConfig.minVolumeCells();
        this.minWorkUnits = GpuCraftConfig.minWorkUnits();
        this.enableGpuBiomes = GpuCraftConfig.enableGpuBiomes();
        this.allowGpuOnMainThread = GpuCraftConfig.allowGpuOnMainThread();
        this.overflowToCpuImmediately = GpuCraftConfig.overflowToCpuImmediately();
        this.passiveBatchingEnabled = GpuCraftConfig.passiveBatchingEnabled();
        this.passiveBatchWindowMicros = GpuCraftConfig.passiveBatchWindowMicros();
        this.passiveSlotWaitMs = GpuCraftConfig.passiveSlotWaitMs();
        this.passiveMinWorkUnits = GpuCraftConfig.passiveMinWorkUnits();
        this.telemetryLogIntervalSec = GpuCraftConfig.telemetryLogIntervalSec();

        configureNativeVram(streamCount, vramBudgetMb, minFreeVramReserveMb, pinnedHostCapMb);
    }

    public void configureNativeVram(int streams, int budgetMb, int reserveMb, int pinnedMb) {
        this.streamCount = Math.max(2, Math.min(24, streams));
        this.vramBudgetMb = Math.max(128, Math.min(1536, budgetMb));
        this.minFreeVramReserveMb = Math.max(512, Math.min(4096, reserveMb));
        this.pinnedHostCapMb = Math.max(32, Math.min(512, pinnedMb));
        if (backend.isAvailable() && !wgaccelDeferred) {
            backend.configure(
                    this.streamCount,
                    this.vramBudgetMb * 1024L * 1024L,
                    this.minFreeVramReserveMb * 1024L * 1024L,
                    this.pinnedHostCapMb * 1024L * 1024L
            );
        }
    }

    public void setServerMainThread(Thread thread) {
        this.serverMainThread = thread;
    }

    public void setWgaccelDeferred(boolean deferred) {
        this.wgaccelDeferred = deferred;
    }

    public boolean isWgaccelDeferred() {
        return wgaccelDeferred;
    }

    public void setBiolithBypass(boolean bypass) {
        this.biolithBypass = bypass;
    }

    public boolean isBiolithBypass() {
        return biolithBypass;
    }

    public Mode mode() { return mode; }
    public void setMode(Mode mode) { this.mode = mode == null ? Mode.AUTO : mode; }

    public boolean isGpuCertified() { return gpuCertified; }
    public void setGpuCertified(boolean certified) {
        this.gpuCertified = certified;
        if (certified) {
            this.consecutiveGpuFailures.set(0);
        }
    }

    public boolean isGpuBiomesCertified() { return gpuBiomesCertified; }
    public void setGpuBiomesCertified(boolean certified) { this.gpuBiomesCertified = certified; }

    public boolean isGpuBiomesFaster() { return gpuBiomesFaster; }
    public void setGpuBiomesFaster(boolean faster) { this.gpuBiomesFaster = faster; }

    /**
     * Whether {@code MultiNoiseBiomeSourceMixin} should offload {@code Climate$RTree} to GPU
     * under the current mode and hardware crossover calibration.
     */
    public boolean isGpuBiomesActiveForCurrentMode() {
        if (!enableGpuBiomes || biolithBypass || mode == Mode.CPU_ONLY
                || !gpuBiomesCertified || wgaccelDeferred || vramPressurePaused || !backend.isAvailable()) {
            return false;
        }
        return mode == Mode.GPU_PREFERRED || gpuBiomesFaster;
    }

    public boolean isVramPressurePaused() { return vramPressurePaused; }
    public void setVramPressurePaused(boolean paused) { this.vramPressurePaused = paused; }

    public int minVolumeCells() { return minVolumeCells; }
    public void setMinVolumeCells(int minCells) { this.minVolumeCells = Math.max(1, minCells); }

    public int minWorkUnits() { return minWorkUnits; }
    public void setMinWorkUnits(int minUnits) { this.minWorkUnits = Math.max(1, minUnits); }

    public void setOverflowToCpuImmediately(boolean overflow) { this.overflowToCpuImmediately = overflow; }
    public boolean overflowToCpuImmediately() { return overflowToCpuImmediately; }

    public void setAllowGpuOnMainThread(boolean allow) { this.allowGpuOnMainThread = allow; }
    public int vramBudgetMb() { return vramBudgetMb; }
    public int minFreeVramReserveMb() { return minFreeVramReserveMb; }
    public int streamCount() { return streamCount; }

    public long gpuDispatches() { return gpuActiveDispatches.get() + gpuPassiveDispatches.get(); }
    public long gpuActiveDispatches() { return gpuActiveDispatches.get(); }
    public long gpuPassiveDispatches() { return gpuPassiveDispatches.get(); }
    public long gpuBiomeDispatches() { return gpuBiomeDispatches.get(); }
    public long gpuCellsEvaluated() { return gpuCellsEvaluated.get(); }
    public long zeroSkipHits() { return zeroSkipHits.get(); }
    public long cpuUnisonOverflows() { return cpuUnisonOverflows.get(); }
    public long cpuBelowThreshold() { return cpuBelowThreshold.get(); }
    public long cpuVramFallbacks() { return cpuVramFallbacks.get(); }
    public long cpuUnsupportedFallbacks() { return cpuUnsupportedFallbacks.get(); }
    public long cpuFallbacks() {
        return cpuUnisonOverflows.get() + cpuBelowThreshold.get()
                + cpuVramFallbacks.get() + cpuUnsupportedFallbacks.get() + cpuOtherFallbacks.get();
    }
    public String lastFailure() { return lastFailure; }
    public void setLastFailure(String msg) { this.lastFailure = msg == null ? "" : msg; }

    public boolean isGpuReadyForPassive() {
        return mode != Mode.CPU_ONLY && gpuCertified && !wgaccelDeferred && !vramPressurePaused && backend.isAvailable();
    }

    public synchronized void startVramWatchdog() {
        if (vramWatchdog != null || !backend.isAvailable() || wgaccelDeferred) {
            return;
        }
        vramWatchdog = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "gpucraft-vram-watchdog");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
        vramWatchdog.scheduleAtFixedRate(this::pollVramWatchdog, 5, 5, TimeUnit.SECONDS);
    }

    private void pollVramWatchdog() {
        try {
            if (!backend.isAvailable() || wgaccelDeferred) {
                return;
            }
            CudaNative.VramStats stats = backend.getVramStats();
            if (stats.deviceTotalBytes() <= 0) {
                return;
            }
            long reserveBytes = minFreeVramReserveMb * 1024L * 1024L;
            if (stats.vramPressurePaused() || stats.deviceFreeBytes() < reserveBytes / 2L) {
                if (!vramPressurePaused) {
                    vramPressurePaused = true;
                    int trimmed = backend.trimIdleBuffers();
                    GpuCraft.LOG.warn("GPUCraft host VRAM pressure detected (free={} MiB < reserve={} MiB); pausing GPU dispatch and trimmed {} idle stream(s).",
                            Math.round(stats.deviceFreeMb()), minFreeVramReserveMb, trimmed);
                }
            } else if (vramPressurePaused && stats.deviceFreeBytes() >= reserveBytes) {
                vramPressurePaused = false;
                GpuCraft.LOG.info("GPUCraft host VRAM recovered (free={} MiB >= reserve={} MiB); resuming GPU dispatch.",
                        Math.round(stats.deviceFreeMb()), minFreeVramReserveMb);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Mixin hot-path entry point for {@code Noise#addToVolume}.
     *
     * @return {@code true} if evaluated on GPU (caller cancels vanilla CPU); {@code false} for CPU execution.
     */
    public boolean tryAddToVolume(
            Noise noise,
            DensityBuffer buffer,
            DensityVolume volume,
            double xzScale,
            double yScale,
            float amplitude
    ) {
        if (bypassHook.get()) {
            return false;
        }
        if (mode == Mode.CPU_ONLY || !gpuCertified || wgaccelDeferred || vramPressurePaused || !backend.isAvailable()) {
            cpuOtherFallbacks.incrementAndGet();
            return false;
        }
        if (!allowGpuOnMainThread && serverMainThread != null && Thread.currentThread() == serverMainThread) {
            cpuOtherFallbacks.incrementAndGet();
            return false;
        }

        int cells = volume.sizeX() * volume.sizeY() * volume.sizeZ();
        if (cells <= 0) {
            cpuBelowThreshold.incrementAndGet();
            return false;
        }

        boolean passive = PassiveChunkContext.isEffectivePassiveWorker();
        if (!passive && mode == Mode.AUTO && cells < minVolumeCells) {
            cpuBelowThreshold.incrementAndGet();
            return false;
        }

        CachedNoiseEntry entry = lookupOrExtract(noise);
        if (entry == null || entry.descriptor == null) {
            cpuUnsupportedFallbacks.incrementAndGet();
            return false;
        }

        NoiseDescriptor desc = entry.descriptor;
        long workUnits = (long) cells * desc.layerCount();
        if (passive) {
            if (workUnits < passiveMinWorkUnits) {
                cpuBelowThreshold.incrementAndGet();
                return false;
            }
        } else if (mode == Mode.AUTO && workUnits < minWorkUnits) {
            cpuBelowThreshold.incrementAndGet();
            return false;
        }

        // Determine zero-skip accumulate flag without triggering DensityBuffer.asArrayUnsafe() dirty hook
        boolean accumulate = true;
        float[] raw;
        if (buffer instanceof DensityBufferAccess access) {
            if (access.gpucraft$isAllZero() && cells <= buffer.size()) {
                accumulate = false;
            }
            raw = access.gpucraft$rawValues();
        } else {
            raw = buffer.asArrayUnsafe();
        }
        if (raw.length < cells) {
            cpuOtherFallbacks.incrementAndGet();
            return false;
        }

        int handle = ensureHandle(entry);
        if (handle <= 0) {
            handleErrorCode(handle, "registerDescriptor");
            return false;
        }

        long t0 = System.nanoTime();
        int rc;
        if (passive && passiveBatchingEnabled && passiveBatchWindowMicros > 0
                && (desc instanceof NoiseDescriptor.PerlinStack || desc instanceof NoiseDescriptor.SmearedPerlinStack)) {
            rc = passiveBatcher.submit(
                    handle, desc, volume, xzScale, yScale, amplitude, raw, cells,
                    accumulate, passiveBatchWindowMicros, passiveSlotWaitMs);
        } else {
            boolean nonBlocking = !passive && mode == Mode.AUTO && overflowToCpuImmediately;
            int waitMs = nonBlocking ? 0 : (passive ? passiveSlotWaitMs : 2);
            rc = backend.evalHandleVolume(
                    handle, desc, volume, xzScale, yScale, amplitude, raw, accumulate, nonBlocking, waitMs);
        }

        // Handle cache eviction recovery (if VRAM governor evicted our handle between calls)
        if (rc == CudaNative.ERR_INVALID_HANDLE) {
            entry.handle = 0;
            handle = ensureHandle(entry);
            if (handle > 0) {
                boolean nonBlocking = !passive && mode == Mode.AUTO && overflowToCpuImmediately;
                int waitMs = nonBlocking ? 0 : (passive ? passiveSlotWaitMs : 2);
                rc = backend.evalHandleVolume(
                        handle, desc, volume, xzScale, yScale, amplitude, raw, accumulate, nonBlocking, waitMs);
            }
        }

        if (rc == CudaNative.OK) {
            if (buffer instanceof DensityBufferAccess access) {
                access.gpucraft$markDirty();
            }
            if (!accumulate) {
                zeroSkipHits.incrementAndGet();
            }
            consecutiveGpuFailures.set(0);
            long elapsed = System.nanoTime() - t0;
            updateEwma(ewmaGpuNsPer1kUnits, (elapsed * 1000L) / Math.max(1L, workUnits));

            long totalDispatches = (passive ? gpuPassiveDispatches.incrementAndGet() : gpuActiveDispatches.incrementAndGet())
                    + (passive ? gpuActiveDispatches.get() : gpuPassiveDispatches.get());
            gpuCellsEvaluated.addAndGet(cells);
            maybeLogTelemetry(totalDispatches, cells, desc.getClass().getSimpleName());
            return true;
        }

        handleErrorCode(rc, "evalHandleVolume");
        return false;
    }

    /**
     * Attempts GPU-accelerated batch lookup of {@code count} climate points against a
     * {@link Climate.ParameterList} R-Tree.
     *
     * @return resolved {@code int[count]} leaf indices paired with {@code leaves}, or {@code null} to fall back to CPU.
     */
    public BiomeBatchResult tryResolveBiomes(
            Climate.ParameterList<Holder<Biome>> parameterList,
            float[] temp, float[] hum, float[] cont,
            float[] eros, float[] depth, float[] weird,
            int count
    ) {
        if (bypassHook.get() || !isGpuBiomesActiveForCurrentMode()) {
            return null;
        }
        if (!allowGpuOnMainThread && serverMainThread != null && Thread.currentThread() == serverMainThread) {
            return null;
        }
        if (count < 64) {
            return null;
        }

        CachedBiomeEntry entry = biomeCache.computeIfAbsent(parameterList, list -> {
            Optional<BiomeTreeExtractor.FlatBiomeTree<Holder<Biome>>> flat = BiomeTreeExtractor.extractBiomes(list);
            return new CachedBiomeEntry(flat.orElse(null));
        });
        return resolveBiomeEntry(entry, temp, hum, cont, eros, depth, weird, count);
    }

    /**
     * Attempts GPU-accelerated batch lookup directly against a raw {@code Climate$RTree} instance
     * (e.g. a single TerraBlender region's R-Tree from {@code IExtendedParameterList.getTree(idx)}).
     */
    public BiomeBatchResult tryResolveBiomesFromTree(
            Object rtree,
            float[] temp, float[] hum, float[] cont,
            float[] eros, float[] depth, float[] weird,
            int count
    ) {
        if (rtree == null || bypassHook.get() || !isGpuBiomesActiveForCurrentMode()) {
            return null;
        }
        if (!allowGpuOnMainThread && serverMainThread != null && Thread.currentThread() == serverMainThread) {
            return null;
        }
        if (count < 64) {
            return null;
        }
        CachedBiomeEntry entry = rtreeBiomeCache.computeIfAbsent(rtree, t -> {
            Optional<BiomeTreeExtractor.FlatBiomeTree<Holder<Biome>>> flat = BiomeTreeExtractor.extractBiomesFromTree(t);
            return new CachedBiomeEntry(flat.orElse(null));
        });
        return resolveBiomeEntry(entry, temp, hum, cont, eros, depth, weird, count);
    }

    private BiomeBatchResult resolveBiomeEntry(
            CachedBiomeEntry entry,
            float[] temp, float[] hum, float[] cont,
            float[] eros, float[] depth, float[] weird,
            int count
    ) {
        if (entry.tree == null) {
            return null;
        }

        int handle = entry.handle;
        if (handle <= 0) {
            synchronized (entry) {
                if (entry.handle <= 0) {
                    int reg = backend.registerBiomeTree(entry.tree);
                    if (reg <= 0) {
                        handleErrorCode(reg, "registerBiomeTree");
                        return null;
                    }
                    entry.handle = reg;
                }
                handle = entry.handle;
            }
        }

        boolean passive = PassiveChunkContext.isEffectivePassiveWorker();
        boolean nonBlocking = !passive && mode == Mode.AUTO && overflowToCpuImmediately;
        int waitMs = nonBlocking ? 0 : (passive ? passiveSlotWaitMs : 2);
        int[] outIdx = new int[count];

        int rc = backend.evalBiomeRTree(handle, temp, hum, cont, eros, depth, weird, count, outIdx, nonBlocking, waitMs);
        if (rc == CudaNative.ERR_INVALID_HANDLE) {
            synchronized (entry) {
                entry.handle = 0;
                int reg = backend.registerBiomeTree(entry.tree);
                if (reg <= 0) {
                    return null;
                }
                entry.handle = reg;
                handle = reg;
            }
            rc = backend.evalBiomeRTree(handle, temp, hum, cont, eros, depth, weird, count, outIdx, nonBlocking, waitMs);
        }

        if (rc == CudaNative.OK) {
            consecutiveGpuFailures.set(0);
            gpuBiomeDispatches.incrementAndGet();
            return new BiomeBatchResult(entry.tree.leaves(), outIdx);
        }

        handleErrorCode(rc, "evalBiomeRTree");
        return null;
    }

    public record BiomeBatchResult(java.util.List<Holder<Biome>> leaves, int[] indices) {}

    public void runVanillaBypassingHook(Runnable action) {
        Boolean prev = bypassHook.get();
        bypassHook.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            bypassHook.set(prev);
        }
    }

    private CachedNoiseEntry lookupOrExtract(Noise noise) {
        ThreadMru mru = threadMru.get();
        if (mru.lastNoise == noise && mru.lastEntry != null) {
            return mru.lastEntry;
        }
        CachedNoiseEntry entry = noiseCache.get(noise);
        if (entry == null) {
            Optional<NoiseDescriptor> extracted = NoiseDescriptor.Extractor.extract(noise);
            entry = new CachedNoiseEntry(extracted.orElse(null));
            noiseCache.put(noise, entry);
        }
        mru.lastNoise = noise;
        mru.lastEntry = entry;
        return entry;
    }

    private int ensureHandle(CachedNoiseEntry entry) {
        int h = entry.handle;
        if (h > 0) {
            return h;
        }
        synchronized (entry) {
            if (entry.handle <= 0) {
                int reg = backend.registerDescriptor(entry.descriptor);
                if (reg <= 0) {
                    return reg;
                }
                entry.handle = reg;
            }
            return entry.handle;
        }
    }

    private void handleErrorCode(int rc, String op) {
        if (rc == CudaNative.ERR_GPU_BUSY) {
            // Mode 1 Unison: GPU streams saturated -> immediately execute on CPU worker in unison!
            cpuUnisonOverflows.incrementAndGet();
            return;
        }
        if (rc == CudaNative.ERR_VRAM_BUDGET || rc == CudaNative.ERR_HOST_VRAM_PRESSURE) {
            // Transient VRAM cap/pressure -> graceful CPU fallback, does NOT trip permanent circuit breaker!
            cpuVramFallbacks.incrementAndGet();
            if (rc == CudaNative.ERR_HOST_VRAM_PRESSURE) {
                vramPressurePaused = true;
            }
            return;
        }
        // Genuine CUDA driver/runtime failure -> 3-strike circuit breaker
        String err = backend.lastError();
        lastFailure = op + " rc=" + rc + (err == null || err.isBlank() ? "" : " (" + err + ")");
        if (consecutiveGpuFailures.incrementAndGet() >= MAX_CONSECUTIVE_GPU_FAILURES) {
            gpuCertified = false;
            gpuBiomesCertified = false;
            GpuCraft.LOG.warn("GPUCraft disabling CUDA dispatch after {} consecutive failures: {}",
                    MAX_CONSECUTIVE_GPU_FAILURES, lastFailure);
        }
        cpuOtherFallbacks.incrementAndGet();
    }

    private void maybeLogTelemetry(long totalDispatches, int cells, String descName) {
        if (!GpuCraftConfig.enableTelemetryLogging()) {
            return;
        }
        if (totalDispatches == 1) {
            lastTelemetryLogNanos.set(System.nanoTime());
            GpuCraft.LOG.info("GPUCraft CUDA v2.0 terrain acceleration ACTIVE: first GPU dispatch succeeded ({} cells, {})",
                    cells, descName);
            return;
        }
        long now = System.nanoTime();
        long prev = lastTelemetryLogNanos.get();
        long intervalNanos = Math.max(10L, telemetryLogIntervalSec) * 1_000_000_000L;
        if (now - prev >= intervalNanos && lastTelemetryLogNanos.compareAndSet(prev, now)) {
            GpuCraft.LOG.info("GPUCraft CUDA telemetry: {}", statusLine());
        }
    }

    public void recordCpuSampleNsPer1kUnits(long nsPer1k) {
        updateEwma(ewmaCpuNsPer1kUnits, nsPer1k);
    }

    private static void updateEwma(AtomicLong field, long sample) {
        long clamped = Math.max(1L, sample);
        long prev = field.get();
        if (prev == 0L) {
            field.compareAndSet(0L, clamped);
        } else {
            field.set((prev * 7L + clamped) / 8L);
        }
    }

    public void clearLocalCaches() {
        noiseCache.clear();
        biomeCache.clear();
        rtreeBiomeCache.clear();
        passiveBatcher.clear();
    }

    public synchronized void shutdown() {
        gpuCertified = false;
        gpuBiomesCertified = false;
        if (vramWatchdog != null) {
            vramWatchdog.shutdownNow();
            try {
                vramWatchdog.awaitTermination(1, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            vramWatchdog = null;
        }
        clearLocalCaches();
        backend.shutdown();
    }

    public String statusLine() {
        CudaNative.VramStats vs = backend.isAvailable() && !wgaccelDeferred ? backend.getVramStats() : CudaNative.VramStats.EMPTY;
        return String.format(Locale.ROOT,
                "GPUCraft v%s GPU: mode=%s, native=%s, certified=%s, biomes=%s%s, streams=%d/%d, "
                        + "vram=%.1f/%dMB (hostFree=%.0fMB%s), minCells=%d, minWork=%d, "
                        + "gpuActive=%d, gpuPassive=%d, gpuBiomes=%d, zeroSkip=%d, "
                        + "cpuUnisonOverflow=%d, cpuBelowThresh=%d, cpuVramFb=%d, gpuCells=%d%s%s",
                GpuCraft.VERSION,
                mode,
                backend.isAvailable(),
                gpuCertified,
                isGpuBiomesActiveForCurrentMode(),
                biolithBypass ? "(biolith-deferred)" : (!gpuBiomesFaster && mode == Mode.AUTO ? "(cpu-faster)" : ""),
                vs.activeSlots(),
                vs.totalSlots() > 0 ? vs.totalSlots() : streamCount,
                vs.trackedVramMb(),
                vramBudgetMb,
                vs.deviceFreeMb(),
                vramPressurePaused ? " PRESSURE" : "",
                minVolumeCells,
                minWorkUnits,
                gpuActiveDispatches.get(),
                gpuPassiveDispatches.get(),
                gpuBiomeDispatches.get(),
                zeroSkipHits.get(),
                cpuUnisonOverflows.get(),
                cpuBelowThreshold.get(),
                cpuVramFallbacks.get(),
                gpuCellsEvaluated.get(),
                wgaccelDeferred ? ", wgaccel=DEFERRED" : "",
                lastFailure.isBlank() ? "" : ", lastFailure=" + lastFailure
        );
    }
}
