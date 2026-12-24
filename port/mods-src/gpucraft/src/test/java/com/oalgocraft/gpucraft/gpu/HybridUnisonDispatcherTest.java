package com.oalgocraft.gpucraft.gpu;

import com.oalgocraft.gpucraft.passive.PassiveChunkContext;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityBufferPool;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.ScopedDensityBuffer;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class HybridUnisonDispatcherTest {
    private static final class MockBackend implements HybridUnisonDispatcher.NativeBackend {
        volatile int nextEvalRc = CudaNative.OK;
        final AtomicInteger evalCalls = new AtomicInteger();
        final AtomicInteger batchCalls = new AtomicInteger();
        final AtomicInteger registerCalls = new AtomicInteger();

        @Override public boolean isAvailable() { return true; }
        @Override public int configure(int s, long b, long r, long p) { return CudaNative.OK; }
        @Override public CudaNative.VramStats getVramStats() { return CudaNative.VramStats.EMPTY; }
        @Override public int trimIdleBuffers() { return 0; }
        @Override public int registerDescriptor(NoiseDescriptor d) { return registerCalls.incrementAndGet(); }
        @Override public int registerBiomeTree(BiomeTreeExtractor.FlatBiomeTree<?> t) { return registerCalls.incrementAndGet(); }
        @Override public void evictHandle(int h) {}
        @Override public void clearCaches() {}

        @Override
        public int evalHandleVolume(
                int handle, NoiseDescriptor desc, DensityVolume vol,
                double xz, double y, float amp, float[] out, boolean acc, boolean nb, int waitMs
        ) {
            evalCalls.incrementAndGet();
            if (nextEvalRc != CudaNative.OK) {
                return nextEvalRc;
            }
            CudaTerrainEngine.dispatchCpuRef(desc, vol, xz, y, amp, out, acc);
            return CudaNative.OK;
        }

        @Override
        public int evalHandleVolumeBatch(
                int handle, int batchCount, int[] taskInts, double[] taskScales, float[] taskAmps,
                float[] packedOut, int totalOutFloats, boolean acc, int waitMs
        ) {
            batchCalls.incrementAndGet();
            return nextEvalRc;
        }

        @Override
        public int evalBiomeRTree(
                int th, float[] t, float[] hu, float[] c, float[] e, float[] d, float[] w,
                int cnt, int[] out, boolean nb, int wm
        ) {
            return nextEvalRc;
        }

        @Override public String lastError() { return "mock error"; }
        @Override public void shutdown() {}
    }

    @Test
    void busyGpuImmediatelyOverflowsToCpuWithoutTrippingCircuitBreaker() {
        MockBackend backend = new MockBackend();
        HybridUnisonDispatcher disp = new HybridUnisonDispatcher(backend);
        disp.setGpuCertified(true);
        disp.setMinVolumeCells(256);
        disp.setMinWorkUnits(256);

        XoroshiroRandomSource rng = new XoroshiroRandomSource(7L, 11L);
        Noise stack = NormalNoise.createParity(-5, 1.0, 1.0).create(rng);
        DensityVolume vol = new DensityVolume(8, 16, 8, 0, 0, 0, 1, 1, 1);
        DensityBuffer buf = DensityBuffer.createUnpooled(vol.size());

        // Simulate saturated GPU returning ERR_GPU_BUSY 10 times
        backend.nextEvalRc = CudaNative.ERR_GPU_BUSY;
        for (int i = 0; i < 10; i++) {
            assertFalse(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        }
        assertEquals(10L, disp.cpuUnisonOverflows());
        assertTrue(disp.isGpuCertified(), "ERR_GPU_BUSY must NEVER trip permanent circuit breaker");
        assertEquals(1, backend.registerCalls.get(), "Noise descriptor handle should be cached after first registration");

        // GPU frees up -> immediately dispatches to GPU again
        backend.nextEvalRc = CudaNative.OK;
        assertTrue(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        assertEquals(1L, disp.gpuActiveDispatches());
    }

    @Test
    void vramBudgetFallbackDoesNotTripPermanentCircuitBreaker() {
        MockBackend backend = new MockBackend();
        HybridUnisonDispatcher disp = new HybridUnisonDispatcher(backend);
        disp.setGpuCertified(true);
        disp.setMinVolumeCells(256);
        disp.setMinWorkUnits(256);

        Noise stack = NormalNoise.createParity(-5, 1.0, 1.0).create(new XoroshiroRandomSource(1L, 2L));
        DensityVolume vol = new DensityVolume(8, 16, 8, 0, 0, 0, 1, 1, 1);
        DensityBuffer buf = DensityBuffer.createUnpooled(vol.size());

        backend.nextEvalRc = CudaNative.ERR_VRAM_BUDGET;
        for (int i = 0; i < 6; i++) {
            assertFalse(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        }
        assertEquals(6L, disp.cpuVramFallbacks());
        assertTrue(disp.isGpuCertified(), "Transient VRAM budget cap must NOT permanently disable GPU");
    }

    @Test
    void mainThreadAndWgaccelGuardsBlockGpuDispatch() {
        MockBackend backend = new MockBackend();
        HybridUnisonDispatcher disp = new HybridUnisonDispatcher(backend);
        disp.setGpuCertified(true);
        disp.setMinVolumeCells(64);
        disp.setMinWorkUnits(64);

        Noise stack = NormalNoise.createParity(-5, 1.0, 1.0).create(new XoroshiroRandomSource(3L, 4L));
        DensityVolume vol = new DensityVolume(4, 16, 4, 0, 0, 0, 1, 1, 1);
        DensityBuffer buf = DensityBuffer.createUnpooled(vol.size());

        // Main thread guard
        disp.setServerMainThread(Thread.currentThread());
        disp.setAllowGpuOnMainThread(false);
        assertFalse(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        assertEquals(0, backend.evalCalls.get());

        // Clear main thread -> WGAccel DEFER_COMPUTE guard
        disp.setServerMainThread(null);
        disp.setWgaccelDeferred(true);
        assertFalse(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        assertFalse(disp.isGpuReadyForPassive());
        assertEquals(0, backend.evalCalls.get());
    }

    @Test
    void passiveWorkerRoutesThroughPassiveBatcher() {
        MockBackend backend = new MockBackend();
        HybridUnisonDispatcher disp = new HybridUnisonDispatcher(backend);
        disp.setGpuCertified(true);
        disp.setMinVolumeCells(4096); // high active threshold
        disp.setMinWorkUnits(65536);

        Noise stack = NormalNoise.createParity(-5, 1.0, 1.0).create(new XoroshiroRandomSource(5L, 6L));
        DensityVolume vol = new DensityVolume(4, 32, 4, 0, 0, 0, 1, 1, 1); // 512 cells * 4 layers = 2048 >= passiveMinWorkUnits
        DensityBuffer buf = DensityBuffer.createUnpooled(vol.size());

        // Active thread skips because below active threshold
        assertFalse(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        assertEquals(1L, disp.cpuBelowThreshold());

        // Passive worker thread routes through PassiveGpuBatcher (single-item zero-copy fast path -> evalCalls)
        boolean prev = PassiveChunkContext.enterPassiveWorker(true);
        try {
            assertTrue(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        } finally {
            PassiveChunkContext.exitPassiveWorker(prev);
        }
        assertEquals(1L, disp.gpuPassiveDispatches());
        assertEquals(1L, disp.passiveBatcher().batchesDispatched());
        assertEquals(1, backend.evalCalls.get());

        // Passive-only idle session (e.g. neighbor halo proto-chunks / BIOMES noise stacks during Mode 2)
        // must also route to gpuPassive even when IS_PASSIVE_WORKER ThreadLocal is false!
        PassiveChunkContext.setPassiveOnlySession(true);
        try {
            assertTrue(disp.tryAddToVolume(stack, buf, vol, 0.25, 0.25, 1.0F));
        } finally {
            PassiveChunkContext.setPassiveOnlySession(false);
        }
        assertEquals(2L, disp.gpuPassiveDispatches());
        assertEquals(0L, disp.gpuActiveDispatches());
    }

    @Test
    void scopedDensityBufferRestoreClearsAllZeroAndPreventsStaleZeroSkip() {
        final boolean[] sawAccumulate = {false};
        HybridUnisonDispatcher.NativeBackend spyBackend = new HybridUnisonDispatcher.NativeBackend() {
            @Override public boolean isAvailable() { return true; }
            @Override public int configure(int s, long b, long r, long p) { return CudaNative.OK; }
            @Override public CudaNative.VramStats getVramStats() { return CudaNative.VramStats.EMPTY; }
            @Override public int trimIdleBuffers() { return 0; }
            @Override public int registerDescriptor(NoiseDescriptor d) { return 1; }
            @Override public int registerBiomeTree(BiomeTreeExtractor.FlatBiomeTree<?> t) { return 1; }
            @Override public void evictHandle(int h) {}
            @Override public void clearCaches() {}
            @Override public int evalHandleVolume(
                    int handle, NoiseDescriptor desc, DensityVolume vol,
                    double xz, double y, float amp, float[] out, boolean acc, boolean nb, int waitMs) {
                sawAccumulate[0] = acc;
                CudaTerrainEngine.dispatchCpuRef(desc, vol, xz, y, amp, out, acc);
                return CudaNative.OK;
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
            @Override public String lastError() { return ""; }
            @Override public void shutdown() {}
        };

        HybridUnisonDispatcher disp = new HybridUnisonDispatcher(spyBackend);
        disp.setGpuCertified(true);
        disp.setMinVolumeCells(64);
        disp.setMinWorkUnits(64);

        Noise stack = NormalNoise.createParity(-5, 1.0, 1.0).create(new XoroshiroRandomSource(9L, 13L));
        DensityBufferPool pool = new DensityBufferPool(8);

        // Acquire a 256-cell buffer, dirty its tail, close, re-acquire at 128 cells, fill(0.0F), close,
        // then re-acquire at 256 cells (triggers ScopedDensityBuffer.restore(256) with non-zero tail!).
        ScopedDensityBuffer b1 = pool.acquire(256);
        b1.fill(1.5F);
        b1.close();

        ScopedDensityBuffer b2 = pool.acquire(128);
        b2.fill(0.0F);
        b2.close();

        ScopedDensityBuffer b3 = pool.acquire(256);
        assertSame(b1, b3, "Pool should reuse the 256-capacity buffer via restore(256)");
        DensityVolume vol = new DensityVolume(4, 16, 4, 0, 0, 0, 1, 1, 1); // 256 cells
        assertTrue(disp.tryAddToVolume(stack, b3, vol, 0.25, 0.25, 1.0F));
        assertTrue(sawAccumulate[0], "Restored ScopedDensityBuffer must NOT take zero-skip accumulate=false");
        b3.close();
    }

    @Test
    void v206StreamPoolExpansionAndThresholds() {
        MockBackend backend = new MockBackend();
        HybridUnisonDispatcher disp = new HybridUnisonDispatcher(backend);
        assertEquals(16, disp.streamCount());
        assertEquals(512, disp.minVolumeCells());
        assertEquals(4096, disp.minWorkUnits());

        disp.configureNativeVram(24, 512, 1536, 128);
        assertEquals(24, disp.streamCount(), "Stream pool must support up to 24 concurrent CUDA streams");
        disp.configureNativeVram(64, 512, 1536, 128);
        assertEquals(24, disp.streamCount(), "Stream pool must clamp cleanly at 24");
    }
}
