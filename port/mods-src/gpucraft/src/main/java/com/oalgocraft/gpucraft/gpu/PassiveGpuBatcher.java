package com.oalgocraft.gpucraft.gpu;

import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Micro-batching coalescer for Mode 2 (Passive GPU-Only Pre-Generation).
 *
 * <p>When multiple passive worldgen workers evaluate the same {@code NoiseStack} handle within a
 * bounded microsecond window (default 400 us), their volumes are packed into a single
 * {@code gpucraft_cuda_eval_handle_volume_batch} CUDA launch to saturate all 28 SMs on GTX 1080 Ti.
 */
public final class PassiveGpuBatcher {
    public static final int MAX_BATCH_SIZE = 8;

    @FunctionalInterface
    public interface BatchExecutor {
        int evalBatch(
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
    }

    @FunctionalInterface
    public interface SingleExecutor {
        int evalSingle(
                int handle,
                NoiseDescriptor descriptor,
                DensityVolume volume,
                double xzScale,
                double yScale,
                float amplitude,
                float[] outBuffer,
                boolean accumulate,
                int waitMs
        );
    }

    private static final class PendingItem {
        final NoiseDescriptor descriptor;
        final DensityVolume volume;
        final double xzScale;
        final double yScale;
        final float amplitude;
        final float[] outBuffer;
        final int cells;
        final boolean accumulate;
        final CompletableFuture<Integer> future = new CompletableFuture<>();

        PendingItem(NoiseDescriptor descriptor, DensityVolume volume, double xzScale, double yScale, float amplitude,
                    float[] outBuffer, int cells, boolean accumulate) {
            this.descriptor = descriptor;
            this.volume = volume;
            this.xzScale = xzScale;
            this.yScale = yScale;
            this.amplitude = amplitude;
            this.outBuffer = outBuffer;
            this.cells = cells;
            this.accumulate = accumulate;
        }
    }

    private static final class HandleBucket {
        final ReentrantLock lock = new ReentrantLock();
        final Condition fullOrDone = lock.newCondition();
        final List<PendingItem> pending = new ArrayList<>(MAX_BATCH_SIZE);
        boolean leaderActive;
    }

    private final BatchExecutor executor;
    private final SingleExecutor singleExecutor;
    private final ConcurrentHashMap<Integer, HandleBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicLong batchesDispatched = new AtomicLong();
    private final AtomicLong itemsCoalesced = new AtomicLong();

    public PassiveGpuBatcher(BatchExecutor executor, SingleExecutor singleExecutor) {
        this.executor = executor;
        this.singleExecutor = singleExecutor;
    }

    public long batchesDispatched() {
        return batchesDispatched.get();
    }

    public long itemsCoalesced() {
        return itemsCoalesced.get();
    }

    public void clear() {
        buckets.clear();
    }

    /**
     * Submits a passive volume task for coalescing. Returns 0 on GPU success or a native error code.
     */
    public int submit(
            int handle,
            NoiseDescriptor descriptor,
            DensityVolume volume,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            int cells,
            boolean accumulate,
            int batchWindowMicros,
            int waitMs
    ) {
        PendingItem item = new PendingItem(descriptor, volume, xzScale, yScale, amplitude, outBuffer, cells, accumulate);
        HandleBucket bucket = buckets.computeIfAbsent(handle, ignored -> new HandleBucket());

        boolean isLeader = false;
        List<PendingItem> batch = null;
        long windowNanos = Math.max(0L, (long) batchWindowMicros * 1_000L);

        bucket.lock.lock();
        try {
            bucket.pending.add(item);
            if (!bucket.leaderActive) {
                bucket.leaderActive = true;
                isLeader = true;
                long remaining = windowNanos;
                while (bucket.pending.size() < MAX_BATCH_SIZE && remaining > 0L) {
                    try {
                        remaining = bucket.fullOrDone.awaitNanos(remaining);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                batch = new ArrayList<>(bucket.pending);
                bucket.pending.clear();
                bucket.leaderActive = false;
                bucket.fullOrDone.signalAll();
            } else if (bucket.pending.size() >= MAX_BATCH_SIZE) {
                bucket.fullOrDone.signalAll();
            }
        } finally {
            bucket.lock.unlock();
        }

        if (isLeader) {
            int rc = executeBatch(handle, batch, waitMs);
            for (PendingItem p : batch) {
                p.future.complete(rc);
            }
            return rc;
        }

        try {
            return item.future.get(Math.max(50, waitMs + 250), TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            return CudaNative.ERR_GPU_BUSY;
        }
    }

    private int executeBatch(int handle, List<PendingItem> batch, int waitMs) {
        int bcount = batch.size();
        if (bcount == 0) {
            return CudaNative.OK;
        }
        // Single-item fast path: avoid allocating packed float[] and double-copying when only 1 passive chunk is active
        if (bcount == 1 && singleExecutor != null) {
            PendingItem p = batch.get(0);
            int rc = singleExecutor.evalSingle(
                    handle, p.descriptor, p.volume, p.xzScale, p.yScale, p.amplitude, p.outBuffer, p.accumulate, waitMs);
            if (rc == CudaNative.OK) {
                batchesDispatched.incrementAndGet();
                itemsCoalesced.incrementAndGet();
            }
            return rc;
        }
        // Check if any item requires accumulate; if mixed, we pass accumulate=true and zero-fill non-acc slices
        boolean anyAccumulate = false;
        int totalFloats = 0;
        for (PendingItem p : batch) {
            if (p.accumulate) {
                anyAccumulate = true;
            }
            totalFloats += p.cells;
        }

        int[] taskInts = new int[bcount * 10];
        double[] taskScales = new double[bcount * 2];
        float[] taskAmps = new float[bcount];
        float[] packedOut = new float[totalFloats];

        int offset = 0;
        for (int i = 0; i < bcount; i++) {
            PendingItem p = batch.get(i);
            DensityVolume v = p.volume;
            int ib = i * 10;
            taskInts[ib] = v.minBlockX();
            taskInts[ib + 1] = v.minBlockY();
            taskInts[ib + 2] = v.minBlockZ();
            taskInts[ib + 3] = v.stepBlockX();
            taskInts[ib + 4] = v.stepBlockY();
            taskInts[ib + 5] = v.stepBlockZ();
            taskInts[ib + 6] = v.sizeX();
            taskInts[ib + 7] = v.sizeY();
            taskInts[ib + 8] = v.sizeZ();
            taskInts[ib + 9] = offset;
            taskScales[i * 2] = p.xzScale;
            taskScales[i * 2 + 1] = p.yScale;
            taskAmps[i] = p.amplitude;
            if (anyAccumulate && p.accumulate) {
                System.arraycopy(p.outBuffer, 0, packedOut, offset, p.cells);
            }
            offset += p.cells;
        }

        int rc = executor.evalBatch(handle, bcount, taskInts, taskScales, taskAmps, packedOut, totalFloats, anyAccumulate, waitMs);
        if (rc == CudaNative.OK) {
            offset = 0;
            for (PendingItem p : batch) {
                System.arraycopy(packedOut, offset, p.outBuffer, 0, p.cells);
                offset += p.cells;
            }
            batchesDispatched.incrementAndGet();
            itemsCoalesced.addAndGet(bcount);
        }
        return rc;
    }
}
