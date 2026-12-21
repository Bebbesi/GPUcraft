package com.oalgocraft.gpucraft.gpu;

import com.oalgocraft.gpucraft.GpuCraft;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SmearedPerlinNoise;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Coordinates GPU vs CPU evaluation for MC 26.4 {@link Noise} volumes with strict
 * bit-exact parity certification and automatic CPU fallback.
 *
 * <p>Per {@code port/GPUCRAFT_DESIGN.md}, GPU dispatch is never enabled until a
 * deterministic parity self-test proves bit-exact agreement with Minecraft's native
 * CPU {@link Noise#addToVolume} implementation.
 */
public final class CudaTerrainEngine {
    public enum Mode {
        AUTO,
        CPU_ONLY
    }

    public record ParityReport(
            boolean cpuRefExact,
            boolean gpuAvailable,
            boolean gpuExact,
            int totalSamples,
            int cpuRefMismatches,
            int gpuMismatches,
            String summary
    ) {}

    /** Package-private native dispatch seam for unit-testing GPU hook gating and circuit breaking. */
    interface NativeBackend {
        boolean isAvailable();

        int eval(
                NoiseDescriptor descriptor,
                DensityVolume volume,
                double xzScale,
                double yScale,
                float amplitude,
                float[] outBuffer,
                boolean accumulate
        );

        String lastError();

        void shutdown();
    }

    private static final NativeBackend CUDA_NATIVE_BACKEND = new NativeBackend() {
        @Override
        public boolean isAvailable() {
            return CudaNative.isLoaded();
        }

        @Override
        public int eval(
                NoiseDescriptor descriptor,
                DensityVolume volume,
                double xzScale,
                double yScale,
                float amplitude,
                float[] outBuffer,
                boolean accumulate
        ) {
            return dispatchNative(descriptor, volume, xzScale, yScale, amplitude, outBuffer, accumulate);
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

    public static final int DEFAULT_MIN_VOLUME_CELLS = 1024;
    static final int MAX_CONSECUTIVE_GPU_FAILURES = 3;

    private final NativeBackend backend;
    private volatile Mode mode = Mode.AUTO;
    private volatile boolean gpuCertified;
    private volatile int minVolumeCells = DEFAULT_MIN_VOLUME_CELLS;
    private volatile String lastFailure = "";

    private final ThreadLocal<Boolean> bypassHook = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private final AtomicInteger consecutiveGpuFailures = new AtomicInteger();
    private final AtomicLong gpuDispatches = new AtomicLong();
    private final AtomicLong cpuFallbacks = new AtomicLong();
    private final AtomicLong gpuCellsEvaluated = new AtomicLong();
    private final ConcurrentHashMap<Noise, Optional<NoiseDescriptor>> descriptorCache = new ConcurrentHashMap<>();

    public CudaTerrainEngine() {
        this(CUDA_NATIVE_BACKEND);
    }

    CudaTerrainEngine(NativeBackend backend) {
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode == null ? Mode.AUTO : mode;
    }

    public boolean isGpuCertified() {
        return gpuCertified;
    }

    public int minVolumeCells() {
        return minVolumeCells;
    }

    public void setMinVolumeCells(int minVolumeCells) {
        this.minVolumeCells = Math.max(1, minVolumeCells);
    }

    public long gpuDispatches() {
        return gpuDispatches.get();
    }

    public long cpuFallbacks() {
        return cpuFallbacks.get();
    }

    public long gpuCellsEvaluated() {
        return gpuCellsEvaluated.get();
    }

    public String lastFailure() {
        return lastFailure;
    }

    /**
     * Mixin entry point invoked at the head of {@code addToVolume} on vanilla
     * {@link net.minecraft.world.level.levelgen.synth.NoiseStack},
     * {@link PerlinNoise}, and {@link SmearedPerlinNoise}.
     *
     * @return {@code true} if the volume was accumulated on the GPU and the caller should
     *         cancel vanilla CPU execution; {@code false} if vanilla CPU execution must run
     *         (leaving {@code buffer} completely untouched).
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
        int cells = volume.sizeX() * volume.sizeY() * volume.sizeZ();
        if (mode != Mode.AUTO || !gpuCertified || cells < minVolumeCells || !backend.isAvailable()) {
            cpuFallbacks.incrementAndGet();
            return false;
        }

        Optional<NoiseDescriptor> maybeDesc = descriptorCache.computeIfAbsent(noise, NoiseDescriptor.Extractor::extract);
        if (maybeDesc.isEmpty()) {
            cpuFallbacks.incrementAndGet();
            return false;
        }

        float[] raw = buffer.asArrayUnsafe();
        if (raw.length < cells) {
            cpuFallbacks.incrementAndGet();
            return false;
        }

        int rc = backend.eval(maybeDesc.get(), volume, xzScale, yScale, amplitude, raw, true);
        if (rc == 0) {
            consecutiveGpuFailures.set(0);
            long dispatches = gpuDispatches.incrementAndGet();
            gpuCellsEvaluated.addAndGet(cells);
            if (dispatches == 1) {
                GpuCraft.LOG.info("GPUCraft CUDA terrain acceleration ACTIVE: first GPU dispatch succeeded ({} cells, {})",
                        cells, maybeDesc.get().getClass().getSimpleName());
            } else if (dispatches % 500 == 0) {
                GpuCraft.LOG.info("GPUCraft CUDA telemetry: {}", statusLine());
            }
            return true;
        }

        String err = backend.lastError();
        lastFailure = "rc=" + rc + (err == null || err.isBlank() ? "" : " (" + err + ")");
        if (consecutiveGpuFailures.incrementAndGet() >= MAX_CONSECUTIVE_GPU_FAILURES) {
            gpuCertified = false;
            GpuCraft.LOG.warn("GPUCraft disabling CUDA terrain dispatch after {} consecutive failures: {}",
                    MAX_CONSECUTIVE_GPU_FAILURES, lastFailure);
        }
        cpuFallbacks.incrementAndGet();
        return false;
    }

    /**
     * Evaluates {@code noise.addToVolume(...)} using CUDA when certified and eligible,
     * transparently falling back to Minecraft's native CPU implementation otherwise.
     */
    public void addToVolume(
            Noise noise,
            DensityBuffer buffer,
            DensityVolume volume,
            double xzScale,
            double yScale,
            float amplitude
    ) {
        if (tryAddToVolume(noise, buffer, volume, xzScale, yScale, amplitude)) {
            return;
        }
        runVanillaBypassingHook(() -> noise.addToVolume(buffer, volume, xzScale, yScale, amplitude));
    }

    /** Wraps a {@link Noise} instance so volume evaluations route through this engine. */
    public Noise wrap(Noise delegate) {
        if (delegate == null || delegate instanceof GpuNoiseWrapper) {
            return delegate;
        }
        return new GpuNoiseWrapper(this, delegate);
    }

    /**
     * Runs a deterministic bit-exact parity verification comparing Minecraft's native
     * {@link PerlinNoise}, {@link SmearedPerlinNoise}, and {@link NormalNoise} against
     * {@link CpuNoiseReference} and (if loaded) the configured native backend.
     */
    public ParityReport verifyParity() {
        DensityVolume volume = new DensityVolume(8, 32, 8, -32, -64, 48, 4, 4, 4);
        int cellCount = volume.sizeX() * volume.sizeY() * volume.sizeZ();

        XoroshiroRandomSource rng = new XoroshiroRandomSource(0x5EED_2604L, 0xCAFE_BABEL);
        PerlinNoise perlin = new PerlinNoise(rng.fork());
        SmearedPerlinNoise smeared = new SmearedPerlinNoise(rng.fork(), 0.25);
        Noise normalStack = NormalNoise.createParity(-7, 1.0, 1.0, 2.0, 2.0, 1.0).create(rng.fork());

        int cpuMismatches = 0;
        int gpuMismatches = 0;
        boolean gpuLoaded = backend.isAvailable();
        boolean gpuRan = gpuLoaded;

        Noise[] cases = {perlin, smeared, normalStack};
        double[] xzScales = {0.015625, 0.03125, 0.25};
        double[] yScales = {0.03125, 0.0625, 0.5};
        float[] amps = {1.0F, 0.75F, 1.25F};

        for (int i = 0; i < cases.length; i++) {
            Noise noise = cases[i];
            Optional<NoiseDescriptor> desc = NoiseDescriptor.Extractor.extract(noise);
            if (desc.isEmpty()) {
                gpuCertified = false;
                return new ParityReport(false, gpuLoaded, false, cellCount * cases.length,
                        cellCount, gpuLoaded ? cellCount : 0,
                        "Descriptor extraction failed for " + noise.getClass().getSimpleName());
            }

            DensityBuffer mcBuf = DensityBuffer.createUnpooled(cellCount);
            mcBuf.fill(0.0F);
            final double xzs = xzScales[i];
            final double ys = yScales[i];
            final float amp = amps[i];
            runVanillaBypassingHook(() -> noise.addToVolume(mcBuf, volume, xzs, ys, amp));

            float[] refOut = new float[cellCount];
            dispatchCpuRef(desc.get(), volume, xzs, ys, amp, refOut, false);
            cpuMismatches += countBitMismatches(mcBuf.asArrayUnsafe(), refOut, cellCount);

            if (gpuRan) {
                float[] gpuOut = new float[cellCount];
                int rc = backend.eval(desc.get(), volume, xzs, ys, amp, gpuOut, false);
                if (rc != 0) {
                    gpuRan = false;
                    lastFailure = "parity rc=" + rc + " (" + backend.lastError() + ")";
                } else {
                    gpuMismatches += countBitMismatches(mcBuf.asArrayUnsafe(), gpuOut, cellCount);
                }
            }
        }

        int totalSamples = cellCount * cases.length;
        boolean cpuExact = cpuMismatches == 0;
        boolean gpuExact = gpuRan && gpuMismatches == 0;
        this.gpuCertified = cpuExact && gpuExact;
        if (this.gpuCertified) {
            consecutiveGpuFailures.set(0);
        }

        String summary;
        if (!gpuLoaded) {
            summary = String.format(Locale.ROOT,
                    "CPU ref vs MC 26.4: %s (%d/%d exact); CUDA DLL not loaded (CPU fallback active)",
                    cpuExact ? "PASS" : "FAIL", totalSamples - cpuMismatches, totalSamples);
        } else if (!gpuRan) {
            summary = String.format(Locale.ROOT,
                    "CPU ref vs MC 26.4: %s; CUDA kernel error: %s (CPU fallback active)",
                    cpuExact ? "PASS" : "FAIL", lastFailure);
        } else {
            summary = String.format(Locale.ROOT,
                    "CPU ref: %s, CUDA GPU: %s (%d/%d bit-exact); GPU dispatch %s",
                    cpuExact ? "PASS" : "FAIL",
                    gpuExact ? "PASS" : "FAIL",
                    totalSamples - gpuMismatches,
                    totalSamples,
                    this.gpuCertified ? "CERTIFIED" : "DISABLED");
        }
        return new ParityReport(cpuExact, gpuLoaded, gpuExact, totalSamples, cpuMismatches, gpuMismatches, summary);
    }

    /**
     * Microbenchmark comparing MC 26.4 native CPU {@code NoiseStack.addToVolume} against
     * {@link CpuNoiseReference} and (when loaded) the native backend.
     */
    public String benchmark(int chunkIterations) {
        int iterations = Math.max(1, Math.min(chunkIterations, 64));
        DensityVolume volume = new DensityVolume(16, 96, 16, 0, -64, 0, 1, 4, 1);
        int cells = volume.sizeX() * volume.sizeY() * volume.sizeZ();
        long totalCells = (long) cells * iterations;

        XoroshiroRandomSource rng = new XoroshiroRandomSource(0x1234_5678L, 0x9ABC_DEF0L);
        Noise stack = NormalNoise.createParity(-7, 1.0, 1.0, 2.0, 2.0, 1.0).create(rng);
        Optional<NoiseDescriptor> desc = NoiseDescriptor.Extractor.extract(stack);
        if (desc.isEmpty()) {
            return "Benchmark failed: could not extract NoiseStack descriptor";
        }

        DensityBuffer mcBuf = DensityBuffer.createUnpooled(cells);
        runVanillaBypassingHook(() -> {
            mcBuf.fill(0.0F);
            stack.addToVolume(mcBuf, volume, 0.25, 0.25, 1.0F);
        });

        long t0 = System.nanoTime();
        runVanillaBypassingHook(() -> {
            for (int i = 0; i < iterations; i++) {
                mcBuf.fill(0.0F);
                stack.addToVolume(mcBuf, volume, 0.25, 0.25, 1.0F);
            }
        });
        long mcNanos = System.nanoTime() - t0;

        float[] refOut = new float[cells];
        long t1 = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            dispatchCpuRef(desc.get(), volume, 0.25, 0.25, 1.0F, refOut, false);
        }
        long refNanos = System.nanoTime() - t1;

        double mcMcells = totalCells / (mcNanos / 1e3);
        double refMcells = totalCells / (refNanos / 1e3);

        if (!backend.isAvailable()) {
            return String.format(Locale.ROOT,
                    "Bench (%d x %d cells): MC CPU %.2f Mcells/s (%.1f ms), CPU ref %.2f Mcells/s (%.1f ms), CUDA DLL not loaded",
                    iterations, cells, mcMcells, mcNanos / 1e6, refMcells, refNanos / 1e6);
        }

        float[] gpuOut = new float[cells];
        int warmupRc = backend.eval(desc.get(), volume, 0.25, 0.25, 1.0F, gpuOut, false);
        if (warmupRc != 0) {
            return String.format(Locale.ROOT,
                    "Bench (%d x %d cells): MC CPU %.2f Mcells/s, CUDA error rc=%d (%s)",
                    iterations, cells, mcMcells, warmupRc, backend.lastError());
        }
        long t2 = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            backend.eval(desc.get(), volume, 0.25, 0.25, 1.0F, gpuOut, false);
        }
        long gpuNanos = System.nanoTime() - t2;
        double gpuMcells = totalCells / (gpuNanos / 1e3);
        int mismatches = countBitMismatches(mcBuf.asArrayUnsafe(), gpuOut, cells);
        double speedup = (double) mcNanos / Math.max(1L, gpuNanos);
        return String.format(Locale.ROOT,
                "Bench (%d x %d cells): MC CPU %.2f Mcells/s (%.1f ms), CUDA GPU %.2f Mcells/s (%.1f ms, %.2fx), bit-mismatches=%d",
                iterations, cells, mcMcells, mcNanos / 1e6, gpuMcells, gpuNanos / 1e6, speedup, mismatches);
    }

    public String statusLine() {
        return "GPU terrain engine: mode=" + mode
                + ", nativeLoaded=" + backend.isAvailable()
                + ", gpuCertified=" + gpuCertified
                + ", minBatchThreshold=" + minVolumeCells
                + ", gpuDispatches=" + gpuDispatches.get()
                + ", cpuFallbacks=" + cpuFallbacks.get()
                + ", gpuCells=" + gpuCellsEvaluated.get()
                + (lastFailure.isBlank() ? "" : ", lastFailure=" + lastFailure);
    }

    public void shutdown() {
        gpuCertified = false;
        descriptorCache.clear();
        backend.shutdown();
    }

    private void runVanillaBypassingHook(Runnable action) {
        Boolean prev = bypassHook.get();
        bypassHook.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            bypassHook.set(prev);
        }
    }

    private static int dispatchNative(
            NoiseDescriptor descriptor,
            DensityVolume volume,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
    ) {
        return switch (descriptor) {
            case NoiseDescriptor.Perlin p -> CudaNative.evalPerlinVolume(
                    p.perms(), p.offsetX(), p.offsetY(), p.offsetZ(),
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    xzScale, yScale, amplitude, outBuffer, accumulate);
            case NoiseDescriptor.SmearedPerlin s -> CudaNative.evalSmearedPerlinVolume(
                    s.perms(), s.offsetX(), s.offsetY(), s.offsetZ(), s.fudgeYScale(),
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    xzScale, yScale, amplitude, outBuffer, accumulate);
            case NoiseDescriptor.PerlinStack st -> CudaNative.evalNoiseStackVolume(
                    st.layerCount(), st.permsFlat(),
                    st.offsetXs(), st.offsetYs(), st.offsetZs(),
                    st.frequencies(), st.layerAmplitudes(),
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    xzScale, yScale, amplitude, outBuffer, accumulate);
        };
    }

    static void dispatchCpuRef(
            NoiseDescriptor descriptor,
            DensityVolume volume,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
    ) {
        switch (descriptor) {
            case NoiseDescriptor.Perlin p -> CpuNoiseReference.evalPerlinVolume(
                    p.perms(), p.offsetX(), p.offsetY(), p.offsetZ(),
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    xzScale, yScale, amplitude, outBuffer, accumulate);
            case NoiseDescriptor.SmearedPerlin s -> CpuNoiseReference.evalSmearedPerlinVolume(
                    s.perms(), s.offsetX(), s.offsetY(), s.offsetZ(), s.fudgeYScale(),
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    xzScale, yScale, amplitude, outBuffer, accumulate);
            case NoiseDescriptor.PerlinStack st -> CpuNoiseReference.evalNoiseStackVolume(
                    st.layerCount(), st.permsFlat(),
                    st.offsetXs(), st.offsetYs(), st.offsetZs(),
                    st.frequencies(), st.layerAmplitudes(),
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    xzScale, yScale, amplitude, outBuffer, accumulate);
        }
    }

    private static int countBitMismatches(float[] expected, float[] actual, int length) {
        int mismatches = 0;
        for (int i = 0; i < length; i++) {
            if (Float.floatToRawIntBits(expected[i]) != Float.floatToRawIntBits(actual[i])) {
                mismatches++;
            }
        }
        return mismatches;
    }

    /** {@link Noise} wrapper that routes {@code addToVolume} through {@link CudaTerrainEngine}. */
    private static final class GpuNoiseWrapper implements Noise {
        private final CudaTerrainEngine engine;
        private final Noise delegate;

        GpuNoiseWrapper(CudaTerrainEngine engine, Noise delegate) {
            this.engine = engine;
            this.delegate = delegate;
        }

        @Override
        public Interval range() {
            return delegate.range();
        }

        @Override
        public float get(double x, double y) {
            return delegate.get(x, y);
        }

        @Override
        public float get(double x, double y, double z) {
            return delegate.get(x, y, z);
        }

        @Override
        public void addToVolume(DensityBuffer buffer, DensityVolume volume, double xzScale, double yScale, float amplitude) {
            engine.addToVolume(delegate, buffer, volume, xzScale, yScale, amplitude);
        }
    }
}
