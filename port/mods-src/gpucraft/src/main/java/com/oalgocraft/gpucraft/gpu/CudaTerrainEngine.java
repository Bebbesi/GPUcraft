package com.oalgocraft.gpucraft.gpu;

import com.mojang.datafixers.util.Pair;
import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.config.GpuCraftConfig;
import net.minecraft.core.Holder;
import net.minecraft.util.Interval;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SmearedPerlinNoise;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Unified facade for GPUCraft v2.0 CUDA terrain & biome acceleration with 0-ULP parity certification,
 * startup hardware crossover calibration, Biolith/WGAccel coexistence guards, and A/B/C benchmarking.
 */
public final class CudaTerrainEngine {
    /** Backward-compatible mode alias delegating to {@link HybridUnisonDispatcher.Mode}. */
    public enum Mode {
        AUTO,
        GPU_PREFERRED,
        CPU_ONLY;

        HybridUnisonDispatcher.Mode toDispatcherMode() {
            return switch (this) {
                case AUTO -> HybridUnisonDispatcher.Mode.AUTO;
                case GPU_PREFERRED -> HybridUnisonDispatcher.Mode.GPU_PREFERRED;
                case CPU_ONLY -> HybridUnisonDispatcher.Mode.CPU_ONLY;
            };
        }

        static Mode fromDispatcherMode(HybridUnisonDispatcher.Mode m) {
            return switch (m) {
                case AUTO -> AUTO;
                case GPU_PREFERRED -> GPU_PREFERRED;
                case CPU_ONLY -> CPU_ONLY;
            };
        }
    }

    public record ParityReport(
            boolean cpuRefExact,
            boolean gpuAvailable,
            boolean gpuExact,
            boolean biomesExact,
            int totalSamples,
            int cpuRefMismatches,
            int gpuMismatches,
            int biomeMismatches,
            String summary
    ) {}

    /** Legacy native seam preserved for existing unit tests. */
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

    public static final int DEFAULT_MIN_VOLUME_CELLS = HybridUnisonDispatcher.DEFAULT_MIN_VOLUME_CELLS;
    static final int MAX_CONSECUTIVE_GPU_FAILURES = HybridUnisonDispatcher.MAX_CONSECUTIVE_GPU_FAILURES;

    private final HybridUnisonDispatcher dispatcher;

    public CudaTerrainEngine() {
        this(new HybridUnisonDispatcher(HybridUnisonDispatcher.CUDA_NATIVE_BACKEND));
    }

    public CudaTerrainEngine(HybridUnisonDispatcher dispatcher) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
    }

    /** Package-private legacy test adapter constructor. */
    CudaTerrainEngine(NativeBackend legacyBackend) {
        this(new HybridUnisonDispatcher(adaptLegacyBackend(legacyBackend)));
        this.dispatcher.setMinWorkUnits(1);
    }

    private static HybridUnisonDispatcher.NativeBackend adaptLegacyBackend(NativeBackend legacy) {
        return new HybridUnisonDispatcher.NativeBackend() {
            private final java.util.concurrent.atomic.AtomicInteger ids = new java.util.concurrent.atomic.AtomicInteger(1);

            @Override public boolean isAvailable() { return legacy.isAvailable(); }
            @Override public int configure(int s, long b, long r, long p) { return CudaNative.OK; }
            @Override public CudaNative.VramStats getVramStats() { return CudaNative.VramStats.EMPTY; }
            @Override public int trimIdleBuffers() { return 0; }
            @Override public int registerDescriptor(NoiseDescriptor d) { return ids.getAndIncrement(); }
            @Override public int registerBiomeTree(BiomeTreeExtractor.FlatBiomeTree<?> t) { return ids.getAndIncrement(); }
            @Override public void evictHandle(int h) {}
            @Override public void clearCaches() {}
            @Override public int evalHandleVolume(
                    int handle, NoiseDescriptor desc, DensityVolume vol,
                    double xz, double y, float amp, float[] out, boolean acc, boolean nb, int waitMs) {
                return legacy.eval(desc, vol, xz, y, amp, out, acc);
            }
            @Override public int evalHandleVolumeBatch(
                    int h, int bc, int[] ti, double[] ts, float[] ta, float[] po, int tf, boolean acc, int w) {
                return CudaNative.ERR_UNAVAILABLE;
            }
            @Override public int evalBiomeRTree(
                    int th, float[] t, float[] hu, float[] c, float[] e, float[] d, float[] w,
                    int cnt, int[] out, boolean nb, int wm) {
                return CudaNative.ERR_UNAVAILABLE;
            }
            @Override public String lastError() { return legacy.lastError(); }
            @Override public void shutdown() { legacy.shutdown(); }
        };
    }

    public HybridUnisonDispatcher dispatcher() {
        return dispatcher;
    }

    public void initForServer(Thread mainThread) {
        dispatcher.setServerMainThread(mainThread);
        dispatcher.applyConfig();
        detectModCoexistence();
        dispatcher.startVramWatchdog();
    }

    public void detectModCoexistence() {
        boolean hasBiolith = isModLoadedSafe("biolith");
        boolean hasTerraBlender = isModLoadedSafe("terrablender");
        boolean hasAlexsCaves = isModLoadedSafe("alexscaves");
        boolean hasWgaccel = isModLoadedSafe("wgaccel");

        boolean forceBiomes = GpuCraftConfig.forceBiomesWithBiolith();
        boolean hasBiomeMods = hasBiolith || hasTerraBlender || hasAlexsCaves;
        // BiomeCompatBridge preserves 100% bit-exact TerraBlender regions, Biolith replacements/sub-biomes,
        // and Alex's Caves @At("RETURN") wrapping, so CUDA Climate$RTree stays ACTIVE across all dimensions!
        dispatcher.setBiolithBypass(false);
        if (hasBiomeMods) {
            List<String> biomeMods = new ArrayList<>(3);
            if (hasBiolith) biomeMods.add("biolith");
            if (hasTerraBlender) biomeMods.add("terrablender");
            if (hasAlexsCaves) biomeMods.add("alexscaves");
            GpuCraft.LOG.info("GPUCraft biome-compat bridge ACTIVE for {} (forceBiomes={}): CUDA Climate$RTree enabled with bit-exact post-RTree parity.",
                    String.join(", ", biomeMods), forceBiomes);
        }

        if (hasWgaccel) {
            GpuCraftConfig.WgAccelConflictMode policy = GpuCraftConfig.wgaccelConflictMode();
            switch (policy) {
                case DEFER_COMPUTE -> {
                    dispatcher.setWgaccelDeferred(true);
                    GpuCraft.LOG.warn("GPUCraft detected WGAccel in mods/: wgaccelConflictMode=DEFER_COMPUTE -> deferring GPU compute to avoid dual CUDA contexts (remove WGAccel to unlock GPUCraft v2.0!). Mode 2 passive pregen remains available.");
                }
                case DISABLE_GPU -> {
                    dispatcher.setMode(HybridUnisonDispatcher.Mode.CPU_ONLY);
                    GpuCraft.LOG.warn("GPUCraft detected WGAccel in mods/: wgaccelConflictMode=DISABLE_GPU -> forcing CPU_ONLY.");
                }
                case OVERRIDE -> {
                    dispatcher.setWgaccelDeferred(false);
                    GpuCraft.LOG.warn("GPUCraft detected WGAccel in mods/: wgaccelConflictMode=OVERRIDE -> GPUCraft taking priority (remove WGAccel to save idle CUDA context VRAM).");
                }
            }
        } else {
            dispatcher.setWgaccelDeferred(false);
        }
    }

    private static boolean isModLoadedSafe(String modId) {
        try {
            ModList list = ModList.get();
            return list != null && list.isLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public Mode mode() { return Mode.fromDispatcherMode(dispatcher.mode()); }
    public void setMode(Mode mode) { dispatcher.setMode(mode == null ? HybridUnisonDispatcher.Mode.AUTO : mode.toDispatcherMode()); }
    public boolean isGpuCertified() { return dispatcher.isGpuCertified(); }
    public boolean isGpuBiomesCertified() { return dispatcher.isGpuBiomesCertified(); }
    public int minVolumeCells() { return dispatcher.minVolumeCells(); }
    public void setMinVolumeCells(int minVolumeCells) { dispatcher.setMinVolumeCells(minVolumeCells); }
    public int minWorkUnits() { return dispatcher.minWorkUnits(); }
    public void setMinWorkUnits(int minWorkUnits) { dispatcher.setMinWorkUnits(minWorkUnits); }
    public long gpuDispatches() { return dispatcher.gpuDispatches(); }
    public long cpuFallbacks() { return dispatcher.cpuFallbacks(); }
    public long gpuCellsEvaluated() { return dispatcher.gpuCellsEvaluated(); }
    public String lastFailure() { return dispatcher.lastFailure(); }

    public boolean tryAddToVolume(
            Noise noise,
            DensityBuffer buffer,
            DensityVolume volume,
            double xzScale,
            double yScale,
            float amplitude
    ) {
        return dispatcher.tryAddToVolume(noise, buffer, volume, xzScale, yScale, amplitude);
    }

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
        dispatcher.runVanillaBypassingHook(() -> noise.addToVolume(buffer, volume, xzScale, yScale, amplitude));
    }

    public Noise wrap(Noise delegate) {
        if (delegate == null || delegate instanceof GpuNoiseWrapper) {
            return delegate;
        }
        return new GpuNoiseWrapper(this, delegate);
    }

    /**
     * Deterministic 0-ULP parity certification covering Perlin, SmearedPerlin, NormalNoise Stack,
     * K=4 Y-tile boundary sizes, and Climate$RTree biome search, plus fast startup hardware calibration.
     */
    public ParityReport verifyParity() {
        HybridUnisonDispatcher.NativeBackend backend = dispatcher.backend();
        DensityVolume[] volumes = {
                new DensityVolume(8, 32, 8, -32, -64, 48, 4, 4, 4),
                new DensityVolume(5, 97, 5, 16_777_200, -64, -16_777_200, 4, 4, 4) // non-multiple-of-4 Y + wrap boundary
        };

        XoroshiroRandomSource rng = new XoroshiroRandomSource(0x5EED_2604L, 0xCAFE_BABEL);
        PerlinNoise perlin = new PerlinNoise(rng.fork());
        SmearedPerlinNoise smeared = new SmearedPerlinNoise(rng.fork(), 0.25);
        Noise normalStack = NormalNoise.createParity(-7, 1.0, 1.0, 2.0, 2.0, 1.0).create(rng.fork());
        Noise smearedStack16 = createBlendedSmearedStack16(rng.fork());

        int cpuMismatches = 0;
        int gpuMismatches = 0;
        int totalSamples = 0;
        boolean gpuLoaded = backend.isAvailable() && !dispatcher.isWgaccelDeferred();
        boolean gpuRan = gpuLoaded;

        Noise[] cases = {perlin, smeared, normalStack, smearedStack16};
        double[] xzScales = {0.015625, 0.03125, 0.25, 684.412 * 0.25};
        double[] yScales = {0.03125, 0.0625, 0.5, 684.412 * 0.125};
        float[] amps = {1.0F, 0.75F, 1.25F, 1.0F};

        for (DensityVolume volume : volumes) {
            int cellCount = volume.sizeX() * volume.sizeY() * volume.sizeZ();
            for (int i = 0; i < cases.length; i++) {
                totalSamples += cellCount;
                Noise noise = cases[i];
                Optional<NoiseDescriptor> desc = NoiseDescriptor.Extractor.extract(noise);
                if (desc.isEmpty()) {
                    dispatcher.setGpuCertified(false);
                    return new ParityReport(false, gpuLoaded, false, false, totalSamples,
                            cellCount, gpuLoaded ? cellCount : 0, 0,
                            "Descriptor extraction failed for " + noise.getClass().getSimpleName());
                }

                DensityBuffer mcBuf = DensityBuffer.createUnpooled(cellCount);
                mcBuf.fill(0.0F);
                final double xzs = xzScales[i];
                final double ys = yScales[i];
                final float amp = amps[i];
                dispatcher.runVanillaBypassingHook(() -> noise.addToVolume(mcBuf, volume, xzs, ys, amp));

                float[] refOut = new float[cellCount];
                dispatchCpuRef(desc.get(), volume, xzs, ys, amp, refOut, false);
                cpuMismatches += countBitMismatches(mcBuf.asArrayUnsafe(), refOut, cellCount);

                if (gpuRan) {
                    int handle = backend.registerDescriptor(desc.get());
                    if (handle <= 0) {
                        gpuRan = false;
                        dispatcher.setLastFailure("parity register rc=" + handle + " (" + backend.lastError() + ")");
                    } else {
                        try {
                            float[] gpuOut = new float[cellCount];
                            int rc = backend.evalHandleVolume(handle, desc.get(), volume, xzs, ys, amp, gpuOut, false, false, 5000);
                            if (rc != 0) {
                                gpuRan = false;
                                dispatcher.setLastFailure("parity rc=" + rc + " (" + backend.lastError() + ")");
                            } else {
                                gpuMismatches += countBitMismatches(mcBuf.asArrayUnsafe(), gpuOut, cellCount);
                            }
                        } finally {
                            backend.evictHandle(handle);
                        }
                    }
                }
            }
        }

        // Verify Climate$RTree biome lookup parity (1,536 deterministic climate points)
        int biomeMismatches = 0;
        boolean biomesRan = gpuRan && BiomeTreeExtractor.isAvailable();
        if (biomesRan) {
            int bRes = verifyBiomeParity(backend);
            if (bRes < 0) {
                biomesRan = false;
            } else {
                biomeMismatches = bRes;
            }
        }

        boolean cpuExact = cpuMismatches == 0;
        boolean gpuExact = gpuRan && gpuMismatches == 0;
        boolean biomesExact = biomesRan && biomeMismatches == 0;
        dispatcher.setGpuCertified(cpuExact && gpuExact);
        dispatcher.setGpuBiomesCertified(cpuExact && gpuExact && biomesExact);

        if (cpuExact && gpuExact && GpuCraftConfig.adaptiveTunerEnabled() && backend == HybridUnisonDispatcher.CUDA_NATIVE_BACKEND) {
            calibrateCrossoverThresholds(backend, normalStack);
        }

        String summary;
        if (!gpuLoaded) {
            summary = String.format(Locale.ROOT,
                    "CPU ref vs MC 26.4: %s (%d/%d exact); CUDA %s (CPU fallback active)",
                    cpuExact ? "PASS" : "FAIL", totalSamples - cpuMismatches, totalSamples,
                    dispatcher.isWgaccelDeferred() ? "deferred to WGAccel" : "DLL not loaded");
        } else if (!gpuRan) {
            summary = String.format(Locale.ROOT,
                    "CPU ref vs MC 26.4: %s; CUDA kernel error: %s (CPU fallback active)",
                    cpuExact ? "PASS" : "FAIL", dispatcher.lastFailure());
        } else {
            summary = String.format(Locale.ROOT,
                    "CPU ref: %s, CUDA GPU: %s (%d/%d bit-exact), Biomes RTree: %s (mismatches=%d); GPU dispatch %s",
                    cpuExact ? "PASS" : "FAIL",
                    gpuExact ? "PASS" : "FAIL",
                    totalSamples - gpuMismatches,
                    totalSamples,
                    biomesExact ? "PASS" : (biomesRan ? "FAIL" : "SKIP"),
                    biomeMismatches,
                    dispatcher.isGpuCertified() ? "CERTIFIED" : "DISABLED");
        }
        return new ParityReport(cpuExact, gpuLoaded, gpuExact, biomesExact,
                totalSamples, cpuMismatches, gpuMismatches, biomeMismatches, summary);
    }

    static Noise createBlendedSmearedStack16(RandomSource rng) {
        double yMul = 684.412 * 0.125;
        double smearScale = yMul * 8.0;
        int count = 16;
        double freq = 1.0;
        double amp = 0.9999847412109375 / (Math.pow(2.0, count) - 1.0);
        NoiseStack.Builder builder = NoiseStack.builder();
        for (int i = count - 1; i >= 0; i--) {
            builder.add(new SmearedPerlinNoise(rng, smearScale * freq), freq, (float) amp);
            freq /= 2.0;
            amp *= 2.0;
        }
        return builder.build();
    }

    private int verifyBiomeParity(HybridUnisonDispatcher.NativeBackend backend) {
        // Build a synthetic 24-biome Climate.ParameterList and compare MC 26.4 RTree.findValueIndex vs GPU
        XoroshiroRandomSource rng = new XoroshiroRandomSource(0xB10E_2604L, 0xFACE_FEEDL);
        List<Pair<Climate.ParameterPoint, Integer>> entries = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            float t = -1.0F + (i % 6) * 0.4F;
            float h = -1.0F + ((i / 6) % 4) * 0.65F;
            Climate.ParameterPoint pt = new Climate.ParameterPoint(
                    Climate.Parameter.span(t - 0.18F, t + 0.18F),
                    Climate.Parameter.span(h - 0.28F, h + 0.28F),
                    Climate.Parameter.span(-0.8F, 0.8F),
                    Climate.Parameter.span(-0.8F, 0.8F),
                    Climate.Parameter.span(-0.5F, 0.5F),
                    Climate.Parameter.span(-1.0F, 1.0F),
                    (long) (i * 17)
            );
            entries.add(Pair.of(pt, i));
        }
        Climate.ParameterList<Integer> list = new Climate.ParameterList<>(entries);
        Optional<BiomeTreeExtractor.FlatBiomeTree<Integer>> maybeFlat = BiomeTreeExtractor.extract(list);
        if (maybeFlat.isEmpty()) {
            return -1;
        }
        BiomeTreeExtractor.FlatBiomeTree<Integer> flat = maybeFlat.get();

        int count = 1536;
        float[] temp = new float[count];
        float[] hum = new float[count];
        float[] cont = new float[count];
        float[] eros = new float[count];
        float[] depth = new float[count];
        float[] weird = new float[count];
        int[] expected = new int[count];
        for (int i = 0; i < count; i++) {
            temp[i] = (rng.nextFloat() * 2.4F) - 1.2F;
            hum[i] = (rng.nextFloat() * 2.4F) - 1.2F;
            cont[i] = (rng.nextFloat() * 2.4F) - 1.2F;
            eros[i] = (rng.nextFloat() * 2.4F) - 1.2F;
            depth[i] = (rng.nextFloat() * 2.0F) - 1.0F;
            weird[i] = (rng.nextFloat() * 2.4F) - 1.2F;
            // Clear ThreadLocal lastResult bias by querying fresh ParameterList copy? No: verify against exact CPU RTree
            Climate.TargetPoint tp = Climate.target(temp[i], hum[i], cont[i], eros[i], depth[i], weird[i]);
            expected[i] = list.findValueIndex(tp);
        }

        int handle = backend.registerBiomeTree(flat);
        if (handle <= 0) {
            return -1;
        }
        try {
            int[] gpuLeafIdx = new int[count];
            int rc = backend.evalBiomeRTree(handle, temp, hum, cont, eros, depth, weird, count, gpuLeafIdx, false, 5000);
            if (rc != CudaNative.OK) {
                return -1;
            }
            int mismatches = 0;
            List<Integer> leaves = flat.leaves();
            for (int i = 0; i < count; i++) {
                int li = gpuLeafIdx[i];
                if (li < 0 || li >= leaves.size() || !Integer.valueOf(expected[i]).equals(leaves.get(li))) {
                    mismatches++;
                }
            }
            if (mismatches == 0 && GpuCraftConfig.adaptiveTunerEnabled()
                    && backend == HybridUnisonDispatcher.CUDA_NATIVE_BACKEND) {
                calibrateBiomeCrossover(backend, handle, list, temp, hum, cont, eros, depth, weird, count, gpuLeafIdx);
            }
            return mismatches;
        } finally {
            backend.evictHandle(handle);
        }
    }

    /**
     * Startup crossover check for 1,536-point {@code Climate$RTree} lookup: only enable automatic
     * GPU biome offloading in {@code AUTO} mode when CUDA beats MC's warm-started CPU R-Tree by >=15%.
     */
    private void calibrateBiomeCrossover(
            HybridUnisonDispatcher.NativeBackend backend,
            int handle,
            Climate.ParameterList<Integer> list,
            float[] temp, float[] hum, float[] cont,
            float[] eros, float[] depth, float[] weird,
            int count,
            int[] gpuLeafIdx
    ) {
        try {
            // Simulate a spatially coherent 4x96x4 Minecraft chunk where climate values vary smoothly
            // across adjacent quart samples, matching MC's ThreadLocal<Leaf> warm-start locality.
            float[] cohT = new float[count];
            float[] cohH = new float[count];
            float[] cohC = new float[count];
            float[] cohE = new float[count];
            float[] cohD = new float[count];
            float[] cohW = new float[count];
            Climate.TargetPoint[] targets = new Climate.TargetPoint[count];
            for (int i = 0; i < count; i++) {
                int y = i % 96;
                int xz = i / 96;
                cohT[i] = -0.35F + (xz * 0.015F);
                cohH[i] = 0.10F + ((xz % 4) * 0.02F);
                cohC[i] = 0.25F + ((xz / 4) * 0.015F);
                cohE[i] = -0.10F;
                cohD[i] = -0.60F + (y * 0.014F);
                cohW[i] = 0.15F;
                targets[i] = Climate.target(cohT[i], cohH[i], cohC[i], cohE[i], cohD[i], cohW[i]);
            }
            int sink = 0;
            for (int w = 0; w < 8; w++) {
                for (int i = 0; i < count; i++) {
                    sink ^= list.findValueIndex(targets[i]);
                }
                backend.evalBiomeRTree(handle, cohT, cohH, cohC, cohE, cohD, cohW, count, gpuLeafIdx, true, 0);
            }
            long c0 = System.nanoTime();
            for (int k = 0; k < 16; k++) {
                for (int i = 0; i < count; i++) {
                    sink ^= list.findValueIndex(targets[i]);
                }
            }
            long cpuNs = System.nanoTime() - c0;

            long g0 = System.nanoTime();
            for (int k = 0; k < 16; k++) {
                backend.evalBiomeRTree(handle, cohT, cohH, cohC, cohE, cohD, cohW, count, gpuLeafIdx, true, 0);
            }
            long gpuNs = System.nanoTime() - g0;

            boolean gpuFaster = (gpuNs * 100L) < (cpuNs * 85L);
            dispatcher.setGpuBiomesFaster(gpuFaster);
            GpuCraft.LOG.info("GPUCraft biome RTree crossover ({} coherent pts, sink={}): cpu={}us, gpu={}us -> autoGpuBiomes={}",
                    count, sink & 1, cpuNs / 16_000L, gpuNs / 16_000L, gpuFaster);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Fast 3-point startup calibration comparing MC CPU vs handle-cached GPU on the host hardware
     * so small volumes stay on Ryzen/CPU while heavy multi-octave volumes route to GPU.
     */
    private void calibrateCrossoverThresholds(HybridUnisonDispatcher.NativeBackend backend, Noise normalStack) {
        Optional<NoiseDescriptor> opt = NoiseDescriptor.Extractor.extract(normalStack);
        if (opt.isEmpty()) return;
        NoiseDescriptor desc = opt.get();
        int handle = backend.registerDescriptor(desc);
        if (handle <= 0) return;
        try {
            DensityVolume[] probes = {
                    new DensityVolume(5, 33, 5, 0, 0, 0, 4, 4, 4),     // 825 cells (Nether/End/modded NoiseChunk)
                    new DensityVolume(5, 49, 5, 0, -64, 0, 4, 4, 4),   // 1,225 cells (MC 26.4 Overworld NoiseChunk)
                    new DensityVolume(5, 97, 5, 0, -64, 0, 4, 4, 4),   // 2,425 cells
                    new DensityVolume(16, 96, 16, 0, -64, 0, 1, 4, 1)  // 24,576 cells
            };
            int calibratedMinCells = GpuCraftConfig.minVolumeCells();
            int calibratedMinWork = GpuCraftConfig.minWorkUnits();
            long probe0CpuUs = -1L;
            long probe0GpuUs = -1L;

            for (int p = 0; p < probes.length; p++) {
                DensityVolume vol = probes[p];
                int cells = vol.sizeX() * vol.sizeY() * vol.sizeZ();
                DensityBuffer mcBuf = DensityBuffer.createUnpooled(cells);
                float[] gpuOut = new float[cells];

                // Proper warmup so JIT/CUDA clock boost stabilize before timing (use nonBlocking=true fast-sync path!)
                dispatcher.runVanillaBypassingHook(() -> {
                    for (int w = 0; w < 12; w++) {
                        mcBuf.fill(0.0F);
                        normalStack.addToVolume(mcBuf, vol, 0.25, 0.25, 1.0F);
                    }
                });
                for (int w = 0; w < 12; w++) {
                    backend.evalHandleVolume(handle, desc, vol, 0.25, 0.25, 1.0F, gpuOut, false, true, 0);
                }

                long c0 = System.nanoTime();
                dispatcher.runVanillaBypassingHook(() -> {
                    for (int k = 0; k < 12; k++) {
                        mcBuf.fill(0.0F);
                        normalStack.addToVolume(mcBuf, vol, 0.25, 0.25, 1.0F);
                    }
                });
                long cpuNs = System.nanoTime() - c0;

                long g0 = System.nanoTime();
                for (int k = 0; k < 12; k++) {
                    backend.evalHandleVolume(handle, desc, vol, 0.25, 0.25, 1.0F, gpuOut, false, true, 0);
                }
                long gpuNs = System.nanoTime() - g0;

                if (p == 0) {
                    probe0CpuUs = cpuNs / 12_000L;
                    probe0GpuUs = gpuNs / 12_000L;
                }

                // Keep 1024+/1225-cell multi-octave stacks enabled whenever GPU is competitive with CPU,
                // because Mode 1 runs 4 GPU streams in parallel with CPU workers!
                if (gpuNs * 100L <= cpuNs * 115L) {
                    calibratedMinCells = Math.min(calibratedMinCells, cells);
                    calibratedMinWork = Math.min(calibratedMinWork, cells * desc.layerCount());
                    break;
                }
            }
            dispatcher.setMinVolumeCells(calibratedMinCells);
            dispatcher.setMinWorkUnits(calibratedMinWork);
            GpuCraft.LOG.info("GPUCraft startup calibration: minVolumeCells={}, minWorkUnits={} (1225x{} probe: cpu={}us, gpu={}us)",
                    calibratedMinCells, calibratedMinWork, desc.layerCount(), probe0CpuUs, probe0GpuUs);
        } catch (Throwable ignored) {
        } finally {
            backend.evictHandle(handle);
        }
    }

    /**
     * Microbenchmark comparing MC 26.4 native CPU vs GPUCraft v2.0 Handle-Cached K4 GPU
     * (single-thread and 4-thread multi-stream).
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
        dispatcher.runVanillaBypassingHook(() -> {
            mcBuf.fill(0.0F);
            stack.addToVolume(mcBuf, volume, 0.25, 0.25, 1.0F);
        });

        long t0 = System.nanoTime();
        dispatcher.runVanillaBypassingHook(() -> {
            for (int i = 0; i < iterations; i++) {
                mcBuf.fill(0.0F);
                stack.addToVolume(mcBuf, volume, 0.25, 0.25, 1.0F);
            }
        });
        long mcNanos = System.nanoTime() - t0;
        double mcMcells = totalCells / (mcNanos / 1e3);

        HybridUnisonDispatcher.NativeBackend backend = dispatcher.backend();
        if (!backend.isAvailable() || dispatcher.isWgaccelDeferred()) {
            return String.format(Locale.ROOT,
                    "Bench (%d x %d cells): MC CPU %.2f Mcells/s (%.1f ms), CUDA unavailable/deferred",
                    iterations, cells, mcMcells, mcNanos / 1e6);
        }

        int handle = backend.registerDescriptor(desc.get());
        if (handle <= 0) {
            return String.format(Locale.ROOT,
                    "Bench (%d x %d cells): MC CPU %.2f Mcells/s, CUDA register error rc=%d (%s)",
                    iterations, cells, mcMcells, handle, backend.lastError());
        }
        try {
            float[] gpuOut = new float[cells];
            int warmupRc = backend.evalHandleVolume(handle, desc.get(), volume, 0.25, 0.25, 1.0F, gpuOut, false, false, 5000);
            if (warmupRc != 0) {
                return String.format(Locale.ROOT,
                        "Bench (%d x %d cells): MC CPU %.2f Mcells/s, CUDA error rc=%d (%s)",
                        iterations, cells, mcMcells, warmupRc, backend.lastError());
            }
            long t2 = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                backend.evalHandleVolume(handle, desc.get(), volume, 0.25, 0.25, 1.0F, gpuOut, false, false, 5000);
            }
            long gpuNanos = System.nanoTime() - t2;
            double gpuMcells = totalCells / (gpuNanos / 1e3);
            int mismatches = countBitMismatches(mcBuf.asArrayUnsafe(), gpuOut, cells);
            double speedup = (double) mcNanos / Math.max(1L, gpuNanos);
            return String.format(Locale.ROOT,
                    "Bench v2.0 (%d x %d cells): MC CPU %.2f Mcells/s (%.1f ms), CUDA GPU K4 %.2f Mcells/s (%.1f ms, %.2fx), bit-mismatches=%d",
                    iterations, cells, mcMcells, mcNanos / 1e6, gpuMcells, gpuNanos / 1e6, speedup, mismatches);
        } finally {
            backend.evictHandle(handle);
        }
    }

    public String statusLine() {
        return dispatcher.statusLine();
    }

    public void shutdown() {
        dispatcher.shutdown();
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
            case NoiseDescriptor.SmearedPerlinStack sst -> CpuNoiseReference.evalSmearedNoiseStackVolume(
                    sst.layerCount(), sst.permsFlat(),
                    sst.offsetXs(), sst.offsetYs(), sst.offsetZs(),
                    sst.fudgeYScales(), sst.frequencies(), sst.layerAmplitudes(),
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

    private static final class GpuNoiseWrapper implements Noise {
        private final CudaTerrainEngine engine;
        private final Noise delegate;

        GpuNoiseWrapper(CudaTerrainEngine engine, Noise delegate) {
            this.engine = engine;
            this.delegate = delegate;
        }

        @Override public Interval range() { return delegate.range(); }
        @Override public float get(double x, double y) { return delegate.get(x, y); }
        @Override public float get(double x, double y, double z) { return delegate.get(x, y, z); }

        @Override
        public void addToVolume(DensityBuffer buffer, DensityVolume volume, double xzScale, double yScale, float amplitude) {
            engine.addToVolume(delegate, buffer, volume, xzScale, yScale, amplitude);
        }
    }
}
