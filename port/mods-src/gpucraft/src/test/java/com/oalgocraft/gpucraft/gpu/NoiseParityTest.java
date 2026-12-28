package com.oalgocraft.gpucraft.gpu;

import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SmearedPerlinNoise;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class NoiseParityTest {
    @Test
    void perlinVolumeMatchesMinecraftBitForBit() {
        XoroshiroRandomSource rng = new XoroshiroRandomSource(123456789L, 987654321L);
        PerlinNoise noise = new PerlinNoise(rng);
        Optional<NoiseDescriptor> maybeDesc = NoiseDescriptor.Extractor.extract(noise);
        assertTrue(maybeDesc.isPresent(), "PerlinNoise descriptor should be extracted");
        NoiseDescriptor.Perlin desc = assertInstanceOf(NoiseDescriptor.Perlin.class, maybeDesc.get());

        // Test both normal coordinates and large coordinates that trigger GradientNoise.wrap()
        DensityVolume[] volumes = {
                new DensityVolume(8, 24, 8, -48, -64, 32, 4, 4, 4),
                new DensityVolume(4, 16, 4, 16_777_200, -32, -16_777_200, 7, 3, 5)
        };

        for (DensityVolume volume : volumes) {
            int cells = volume.sizeX() * volume.sizeY() * volume.sizeZ();
            DensityBuffer mcBuf = DensityBuffer.createUnpooled(cells);
            mcBuf.fill(0.5F);
            noise.addToVolume(mcBuf, volume, 0.03125, 0.0625, 1.375F);

            float[] refBuf = new float[cells];
            java.util.Arrays.fill(refBuf, 0.5F);
            CpuNoiseReference.evalPerlinVolume(
                    desc.perms(), desc.offsetX(), desc.offsetY(), desc.offsetZ(),
                    volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                    volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                    volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                    0.03125, 0.0625, 1.375F, refBuf, true);

            assertBitExact(mcBuf.asArrayUnsafe(), refBuf, cells);
        }
    }

    @Test
    void smearedPerlinVolumeMatchesMinecraftBitForBit() {
        XoroshiroRandomSource rng = new XoroshiroRandomSource(0x1122334455667788L, 0x8877665544332211L);
        SmearedPerlinNoise noise = new SmearedPerlinNoise(rng, 0.25);
        Optional<NoiseDescriptor> maybeDesc = NoiseDescriptor.Extractor.extract(noise);
        assertTrue(maybeDesc.isPresent(), "SmearedPerlinNoise descriptor should be extracted");
        NoiseDescriptor.SmearedPerlin desc = assertInstanceOf(NoiseDescriptor.SmearedPerlin.class, maybeDesc.get());

        // Span negative and positive Y so both branches of computeFudgeY are exercised
        DensityVolume volume = new DensityVolume(6, 32, 6, -16, -8, 12, 2, 1, 2);
        int cells = volume.sizeX() * volume.sizeY() * volume.sizeZ();

        DensityBuffer mcBuf = DensityBuffer.createUnpooled(cells);
        mcBuf.fill(0.0F);
        noise.addToVolume(mcBuf, volume, 0.125, 0.0625, 0.875F);

        float[] refBuf = new float[cells];
        CpuNoiseReference.evalSmearedPerlinVolume(
                desc.perms(), desc.offsetX(), desc.offsetY(), desc.offsetZ(), desc.fudgeYScale(),
                volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                0.125, 0.0625, 0.875F, refBuf, false);

        assertBitExact(mcBuf.asArrayUnsafe(), refBuf, cells);
    }

    @Test
    void normalNoiseStackVolumeAndBatchMatchMinecraftBitForBit() {
        XoroshiroRandomSource rng = new XoroshiroRandomSource(0xCAFEBABEL, 0xDEADBEEFL);
        Noise stack = NormalNoise.createParity(-7, 1.0, 1.0, 2.0, 2.0, 2.0, 1.0).create(rng);

        Optional<NoiseDescriptor> maybeDesc = NoiseDescriptor.Extractor.extract(stack);
        assertTrue(maybeDesc.isPresent(), "NormalNoise NoiseStack descriptor should be extracted");
        NoiseDescriptor.PerlinStack desc = assertInstanceOf(NoiseDescriptor.PerlinStack.class, maybeDesc.get());
        assertEquals(12, desc.layerCount(), "6 non-zero octaves -> 12 Perlin layers");

        // 1. Volume test
        DensityVolume volume = new DensityVolume(8, 32, 8, -64, -64, -64, 4, 4, 4);
        int cells = volume.sizeX() * volume.sizeY() * volume.sizeZ();
        DensityBuffer mcBuf = DensityBuffer.createUnpooled(cells);
        mcBuf.fill(0.0F);
        stack.addToVolume(mcBuf, volume, 0.25, 0.5, 1.0F);

        float[] refBuf = new float[cells];
        CpuNoiseReference.evalNoiseStackVolume(
                desc.layerCount(), desc.permsFlat(),
                desc.offsetXs(), desc.offsetYs(), desc.offsetZs(),
                desc.frequencies(), desc.layerAmplitudes(),
                volume.minBlockX(), volume.minBlockY(), volume.minBlockZ(),
                volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ(),
                volume.sizeX(), volume.sizeY(), volume.sizeZ(),
                0.25, 0.5, 1.0F, refBuf, false);

        assertBitExact(mcBuf.asArrayUnsafe(), refBuf, cells);

        // 2. Arbitrary point batch test
        int count = 256;
        double[] xs = new double[count];
        double[] ys = new double[count];
        double[] zs = new double[count];
        float[] mcPoints = new float[count];
        for (int i = 0; i < count; i++) {
            xs[i] = (i - 128) * 1.375;
            ys[i] = (i - 64) * 0.75;
            zs[i] = (i * 3 - 200) * 2.125;
            mcPoints[i] = stack.get(xs[i], ys[i], zs[i]);
        }
        float[] refPoints = new float[count];
        CpuNoiseReference.evalNoiseStackBatch(
                desc.layerCount(), desc.permsFlat(),
                desc.offsetXs(), desc.offsetYs(), desc.offsetZs(),
                desc.frequencies(), desc.layerAmplitudes(),
                xs, ys, zs, refPoints, count);

        assertBitExact(mcPoints, refPoints, count);
    }

    @Test
    void customModdedNoiseFallsBackSafelyToCpu() {
        Noise customNoise = new Noise() {
            @Override
            public Interval range() {
                return Interval.ofSymmetric(1.0F);
            }

            @Override
            public float get(double x, double y) {
                return (float) (x + y);
            }

            @Override
            public float get(double x, double y, double z) {
                return (float) ((x * 0.1) + (y * 0.2) + (z * 0.3));
            }
        };

        assertTrue(NoiseDescriptor.Extractor.extract(customNoise).isEmpty(),
                "Custom modded Noise must not be extracted as vanilla");

        CudaTerrainEngine engine = new CudaTerrainEngine();
        Noise wrapped = engine.wrap(customNoise);

        DensityVolume volume = new DensityVolume(4, 4, 4, 0, 0, 0, 1, 1, 1);
        int cells = 64;
        DensityBuffer expected = DensityBuffer.createUnpooled(cells);
        expected.fill(0.0F);
        customNoise.addToVolume(expected, volume, 1.0, 1.0, 1.0F);

        DensityBuffer actual = DensityBuffer.createUnpooled(cells);
        actual.fill(0.0F);
        wrapped.addToVolume(actual, volume, 1.0, 1.0, 1.0F);

        assertBitExact(expected.asArrayUnsafe(), actual.asArrayUnsafe(), cells);
        assertEquals(1L, engine.cpuFallbacks());
        assertEquals(0L, engine.gpuDispatches());
    }

    @Test
    void terrainEngineParitySelfTestPassesCpuReference() {
        CudaTerrainEngine engine = new CudaTerrainEngine();
        CudaTerrainEngine.ParityReport report = engine.verifyParity();

        assertTrue(report.cpuRefExact(), "CPU reference must match MC 26.4 bit-for-bit: " + report.summary());
        assertEquals(0, report.cpuRefMismatches());
        assertTrue(report.totalSamples() > 0);
        if (report.gpuAvailable()) {
            assertTrue(report.gpuExact(), "Loaded CUDA GPU must match MC 26.4 bit-for-bit: " + report.summary());
            assertTrue(engine.isGpuCertified());
        } else {
            assertFalse(engine.isGpuCertified());
        }
    }

    @Test
    void liveCudaSmokeParityAndBenchmarkPass() {
        assertTrue(CudaNative.isLoaded(), "gpucraft_cuda.dll must load from mod resources");
        String probe = CudaNative.probe();
        String smoke = CudaNative.runKernelSmokeTest();
        assertTrue(smoke.startsWith("PASS|"), "CUDA smoke test must pass: " + smoke);

        CudaTerrainEngine engine = new CudaTerrainEngine();
        CudaTerrainEngine.ParityReport report = engine.verifyParity();
        assertTrue(report.gpuAvailable(), "CUDA GPU must be available: " + report.summary());
        assertTrue(report.gpuExact(), "CUDA GPU must match MC 26.4 bit-for-bit: " + report.summary());
        assertEquals(0, report.gpuMismatches());
        assertTrue(engine.isGpuCertified());

        String bench = engine.benchmark(8);
        assertTrue(bench.contains("bit-mismatches=0"), "Benchmark must have 0 bit mismatches: " + bench);
        System.out.println("[GPUCraft Live CUDA] " + probe);
        System.out.println("[GPUCraft Live CUDA] " + report.summary());
        System.out.println("[GPUCraft Live CUDA] " + bench);
    }

    @Test
    void hookThresholdGatingTelemetryAndCircuitBreakerWork() {
        // Fake native backend backed by bit-exact CpuNoiseReference, with toggleable failure injection
        final boolean[] failNext = {false};
        CudaTerrainEngine.NativeBackend fakeGpu = new CudaTerrainEngine.NativeBackend() {
            @Override
            public boolean isAvailable() {
                return true;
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
                if (failNext[0]) {
                    return -42;
                }
                CudaTerrainEngine.dispatchCpuRef(descriptor, volume, xzScale, yScale, amplitude, outBuffer, accumulate);
                return 0;
            }

            @Override
            public String lastError() {
                return "simulated cuda error";
            }

            @Override
            public void shutdown() {}
        };

        CudaTerrainEngine engine = new CudaTerrainEngine(fakeGpu);
        engine.setMinVolumeCells(512);

        // Before parity verification, hook must not dispatch to GPU
        XoroshiroRandomSource rng = new XoroshiroRandomSource(42L, 99L);
        Noise stack = NormalNoise.createParity(-5, 1.0, 1.0).create(rng);
        DensityVolume largeVol = new DensityVolume(8, 16, 8, 0, 0, 0, 1, 1, 1); // 1024 cells >= 512
        DensityVolume smallVol = new DensityVolume(4, 8, 4, 0, 0, 0, 1, 1, 1);  // 128 cells < 512

        DensityBuffer buf = DensityBuffer.createUnpooled(1024);
        buf.fill(0.0F);
        assertFalse(engine.tryAddToVolume(stack, buf, largeVol, 0.25, 0.25, 1.0F));
        assertEquals(0L, engine.gpuDispatches());
        assertEquals(1L, engine.cpuFallbacks());

        // Parity verification certifies GPU
        CudaTerrainEngine.ParityReport report = engine.verifyParity();
        assertTrue(report.cpuRefExact());
        assertTrue(report.gpuExact());
        assertTrue(engine.isGpuCertified());

        // Small volume below threshold -> falls back to CPU without modifying buffer
        DensityBuffer smallBuf = DensityBuffer.createUnpooled(128);
        smallBuf.fill(3.25F);
        assertFalse(engine.tryAddToVolume(stack, smallBuf, smallVol, 0.25, 0.25, 1.0F));
        assertEquals(3.25F, smallBuf.get(0));
        assertEquals(2L, engine.cpuFallbacks());

        // Large volume at/above threshold -> dispatches to GPU and matches MC bit-for-bit
        DensityBuffer expected = DensityBuffer.createUnpooled(1024);
        expected.fill(0.0F);
        stack.addToVolume(expected, largeVol, 0.25, 0.25, 1.0F);

        buf.fill(0.0F);
        assertTrue(engine.tryAddToVolume(stack, buf, largeVol, 0.25, 0.25, 1.0F));
        assertBitExact(expected.asArrayUnsafe(), buf.asArrayUnsafe(), 1024);
        assertEquals(1L, engine.gpuDispatches());
        assertEquals(1024L, engine.gpuCellsEvaluated());

        // CPU_ONLY mode disables GPU dispatch
        engine.setMode(CudaTerrainEngine.Mode.CPU_ONLY);
        assertFalse(engine.tryAddToVolume(stack, buf, largeVol, 0.25, 0.25, 1.0F));
        assertEquals(3L, engine.cpuFallbacks());

        // Re-enable AUTO and trip circuit breaker after 3 consecutive native failures
        engine.setMode(CudaTerrainEngine.Mode.AUTO);
        failNext[0] = true;
        for (int i = 0; i < CudaTerrainEngine.MAX_CONSECUTIVE_GPU_FAILURES; i++) {
            assertFalse(engine.tryAddToVolume(stack, buf, largeVol, 0.25, 0.25, 1.0F));
        }
        assertFalse(engine.isGpuCertified(), "Circuit breaker must disable GPU after consecutive failures");
        assertTrue(engine.lastFailure().contains("simulated cuda error"));
        assertTrue(engine.statusLine().contains("minCells=512"));
    }

    @Test
    void liveCudaBiomesRTreeAndSmearedStackParityPass() {
        assertTrue(CudaNative.isLoaded(), "gpucraft_cuda.dll must load");
        CudaTerrainEngine engine = new CudaTerrainEngine();
        CudaTerrainEngine.ParityReport report = engine.verifyParity();
        assertTrue(report.gpuExact(), "GPU noise parity failed: " + report.summary());
        assertTrue(report.biomesExact(), "GPU Climate$RTree biome parity failed: " + report.summary());
        assertEquals(0, report.biomeMismatches());
        assertTrue(engine.isGpuBiomesCertified());

        // Regression test for typed Holder<Biome> leaf list (prevents Object[] -> Holder[] ClassCastException)
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> h0 = net.minecraft.core.Holder.direct(null);
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> h1 = net.minecraft.core.Holder.direct(null);
        var list = new net.minecraft.world.level.biome.Climate.ParameterList<>(java.util.List.of(
                com.mojang.datafixers.util.Pair.of(
                        new net.minecraft.world.level.biome.Climate.ParameterPoint(
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 0.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F), 0L), h0),
                com.mojang.datafixers.util.Pair.of(
                        new net.minecraft.world.level.biome.Climate.ParameterPoint(
                                net.minecraft.world.level.biome.Climate.Parameter.span(0.1F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F),
                                net.minecraft.world.level.biome.Climate.Parameter.span(-1.0F, 1.0F), 0L), h1)
        ));
        // Force GPU_PREFERRED to exercise the typed Holder<Biome> GPU RTree JNI path even when CPU wins small-batch crossover
        engine.setMode(CudaTerrainEngine.Mode.GPU_PREFERRED);
        int count = 64;
        float[] temp = new float[count];
        float[] zeros = new float[count];
        for (int i = 0; i < count; i++) temp[i] = i < 32 ? -0.5F : 0.5F;
        HybridUnisonDispatcher.BiomeBatchResult res = engine.dispatcher().tryResolveBiomes(
                list, temp, zeros, zeros, zeros, zeros, zeros, count);
        assertNotNull(res, "GPU biome resolver must succeed with typed Holder<Biome> list");
        for (int i = 0; i < count; i++) {
            net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> got = res.leaves().get(res.indices()[i]);
            assertSame(i < 32 ? h0 : h1, got);
        }

        // Verify 16-layer Overworld BlendedNoise SmearedPerlinStack across both K=1 (<=4096) and K=4 (>4096) kernels
        Noise smearedStack16 = CudaTerrainEngine.createBlendedSmearedStack16(
                new XoroshiroRandomSource(0x155L, 0x791L));
        Optional<NoiseDescriptor> maybeDesc = NoiseDescriptor.Extractor.extract(smearedStack16);
        assertTrue(maybeDesc.isPresent());
        NoiseDescriptor.SmearedPerlinStack desc = assertInstanceOf(NoiseDescriptor.SmearedPerlinStack.class, maybeDesc.get());
        assertEquals(16, desc.layerCount());

        int handle = CudaNative.registerSmearedNoiseStack(
                desc.layerCount(), desc.permsFlat(),
                desc.offsetXs(), desc.offsetYs(), desc.offsetZs(),
                desc.fudgeYScales(), desc.frequencies(), desc.layerAmplitudes());
        assertTrue(handle > 0, "registerSmearedNoiseStack must succeed");
        try {
            DensityVolume[] vols = {
                    new DensityVolume(5, 97, 5, 144, -64, -800, 4, 4, 4),   // 2425 cells -> K1 kernel
                    new DensityVolume(5, 193, 5, 144, -64, -800, 4, 2, 4)   // 4825 cells -> K4 kernel
            };
            double xzMul = 684.412 * 0.25;
            double yMul = 684.412 * 0.125;
            for (DensityVolume vol : vols) {
                int cells = vol.size();
                for (boolean acc : new boolean[]{false, true}) {
                    DensityBuffer mcBuf = DensityBuffer.createUnpooled(cells);
                    mcBuf.fill(acc ? 0.375F : 0.0F);
                    smearedStack16.addToVolume(mcBuf, vol, xzMul, yMul, 1.0F);

                    float[] gpuOut = new float[cells];
                    if (acc) java.util.Arrays.fill(gpuOut, 0.375F);
                    int rc = CudaNative.evalHandleVolume(
                            handle,
                            vol.minBlockX(), vol.minBlockY(), vol.minBlockZ(),
                            vol.stepBlockX(), vol.stepBlockY(), vol.stepBlockZ(),
                            vol.sizeX(), vol.sizeY(), vol.sizeZ(),
                            xzMul, yMul, 1.0F, gpuOut, acc, false, 5000);
                    assertEquals(CudaNative.OK, rc);
                    assertBitExact(mcBuf.asArrayUnsafe(), gpuOut, cells);
                }
            }
        } finally {
            CudaNative.evictHandle(handle);
        }

        assertTrue(engine.statusLine().startsWith("GPUCraft v" + com.oalgocraft.gpucraft.GpuCraft.VERSION + " "),
                "statusLine must report current mod version: " + engine.statusLine());
    }

    private static void assertBitExact(float[] expected, float[] actual, int length) {
        for (int i = 0; i < length; i++) {
            int eb = Float.floatToRawIntBits(expected[i]);
            int ab = Float.floatToRawIntBits(actual[i]);
            if (eb != ab) {
                fail("Bit mismatch at index " + i + ": expected=" + expected[i]
                        + " (0x" + Integer.toHexString(eb) + "), actual=" + actual[i]
                        + " (0x" + Integer.toHexString(ab) + ")");
            }
        }
    }
}
