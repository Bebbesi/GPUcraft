package com.techoptimizer.tracking;

import com.techoptimizer.api.IMachineTracker;
import com.techoptimizer.api.LodLevel;
import com.techoptimizer.api.TechModAdapter;
import com.techoptimizer.api.TrackedMachineState;
import com.techoptimizer.api.VisualDecision;
import com.techoptimizer.config.ConfigManager;
import com.techoptimizer.detection.DetectionResult;
import com.techoptimizer.detection.ModDetectionManager;
import com.techoptimizer.lod.LODManager;
import com.techoptimizer.update.AdaptiveUpdateManager;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Spatial index and amortized visual-state tracker for tech-mod {@link BlockEntity} instances.
 * <p>
 * Organizes tracked machines by {@link ChunkPos} key ({@code long}) and {@link BlockPos#asLong()}
 * to avoid full-world scans and per-frame allocations.
 */
public final class BlockEntityTracker implements IMachineTracker {
    public static final int DEFAULT_MAX_UPDATES_PER_TICK = 128;
    public static final long DEFAULT_TICK_BUDGET_NANOS = 250_000L; // 0.25 ms

    private final ModDetectionManager detectionManager;
    private final LODManager lodManager;
    private final AdaptiveUpdateManager adaptiveUpdateManager;

    private final Long2ObjectOpenHashMap<Long2ObjectOpenHashMap<TrackedMachineState>> chunkIndex = new Long2ObjectOpenHashMap<>();
    private final ConcurrentHashMap<Long, TrackedMachineState> byPos = new ConcurrentHashMap<>();
    private final List<Long> roundRobinKeys = new ArrayList<>();
    private final Object indexLock = new Object();

    private volatile double cameraX;
    private volatile double cameraY;
    private volatile double cameraZ;
    private volatile long currentClientTick;

    private int maxUpdatesPerTick = DEFAULT_MAX_UPDATES_PER_TICK;
    private long maxTickBudgetNanos = DEFAULT_TICK_BUDGET_NANOS;
    private int roundRobinCursor = 0;

    public BlockEntityTracker(
        ConfigManager configManager,
        ModDetectionManager detectionManager,
        LODManager lodManager,
        AdaptiveUpdateManager adaptiveUpdateManager
    ) {
        this(detectionManager, lodManager, adaptiveUpdateManager);
    }

    public BlockEntityTracker(
        ModDetectionManager detectionManager,
        LODManager lodManager,
        AdaptiveUpdateManager adaptiveUpdateManager
    ) {
        this.detectionManager = detectionManager;
        this.lodManager = lodManager;
        this.adaptiveUpdateManager = adaptiveUpdateManager;
    }

    public void setCameraPosition(double x, double y, double z) {
        this.cameraX = x;
        this.cameraY = y;
        this.cameraZ = z;
    }

    public void setTickBudget(int maxMachinesPerTick, long maxNanosPerTick) {
        this.maxUpdatesPerTick = Math.max(1, maxMachinesPerTick);
        this.maxTickBudgetNanos = Math.max(1_000L, maxNanosPerTick);
    }

    @Override
    public VisualDecision evaluateBlockEntity(
        BlockEntity blockEntity,
        double cameraX,
        double cameraY,
        double cameraZ,
        boolean inFrustum
    ) {
        if (blockEntity == null) {
            return VisualDecision.FULL;
        }
        this.cameraX = cameraX;
        this.cameraY = cameraY;
        this.cameraZ = cameraZ;

        DetectionResult detection = detectionManager.detect(blockEntity);
        if (!detection.shouldTrack()) {
            return VisualDecision.FULL;
        }

        boolean hasActiveAnimation = detectionManager.findAdapter(detection.modId())
            .map(adapter -> safeHasActiveAnimation(adapter, blockEntity))
            .orElse(true);

        BlockPos pos = blockEntity.getBlockPos();
        return evaluateEntry(
            pos.asLong(),
            pos,
            detection,
            cameraX,
            cameraY,
            cameraZ,
            inFrustum,
            false,
            hasActiveAnimation
        );
    }

    /**
     * Evaluates and indexes a machine entry by coordinates and {@link DetectionResult}.
     * Exposed for both runtime callers (with occlusion state) and unit tests.
     */
    public VisualDecision evaluateEntry(
        long posLong,
        BlockPos pos,
        DetectionResult detection,
        double cameraX,
        double cameraY,
        double cameraZ,
        boolean inFrustum,
        boolean occluded,
        boolean hasActiveAnimation
    ) {
        if (detection == null || !detection.shouldTrack()) {
            return VisualDecision.FULL;
        }

        BlockPos immutablePos = pos.immutable();
        double dx = (immutablePos.getX() + 0.5) - cameraX;
        double dy = (immutablePos.getY() + 0.5) - cameraY;
        double dz = (immutablePos.getZ() + 0.5) - cameraZ;
        double distanceSq = dx * dx + dy * dy + dz * dz;

        TrackedMachineState existing = byPos.get(posLong);
        LodLevel previousLod = existing != null ? existing.lodLevel() : null;
        LodLevel newLod = lodManager.resolveLod(distanceSq, previousLod, detection.whitelisted(), detection.blacklisted());

        VisualDecision decision = adaptiveUpdateManager.evaluateVisualDecision(
            posLong,
            currentClientTick,
            newLod,
            inFrustum,
            occluded,
            detection.whitelisted(),
            hasActiveAnimation
        );

        long lastUpdate = decision.shouldExtractAndSubmit()
            ? currentClientTick
            : (existing != null ? existing.lastVisualUpdateTick() : currentClientTick);
        boolean effectiveOccluded = occluded
            || (!decision.shouldExtractAndSubmit()
                && inFrustum
                && newLod != LodLevel.SUSPENDED
                && existing != null
                && existing.occluded());

        TrackedMachineState updated = new TrackedMachineState(
            immutablePos,
            detection.blockEntityId(),
            detection.modId(),
            detection.category(),
            distanceSq,
            newLod,
            decision.effectiveIntervalTicks(),
            lastUpdate,
            inFrustum,
            effectiveOccluded,
            detection.whitelisted(),
            detection.blacklisted()
        );

        putState(posLong, immutablePos, updated);
        return decision;
    }

    public void updateOcclusion(BlockPos pos, boolean occluded) {
        if (pos == null) {
            return;
        }
        long posLong = pos.asLong();
        TrackedMachineState existing = byPos.get(posLong);
        if (existing != null && existing.occluded() != occluded) {
            TrackedMachineState updated = existing.withVisualDecision(
                existing.lodLevel(),
                existing.updateIntervalTicks(),
                existing.lastVisualUpdateTick(),
                existing.visibleInFrustum(),
                occluded
            );
            putState(posLong, existing.pos(), updated);
        }
    }

    @Override
    public Optional<TrackedMachineState> getTrackedState(BlockPos pos) {
        if (pos == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byPos.get(pos.asLong()));
    }

    @Override
    public Collection<TrackedMachineState> getAllTrackedStates() {
        return Collections.unmodifiableCollection(byPos.values());
    }

    public Collection<TrackedMachineState> getTrackedInChunk(ChunkPos chunkPos) {
        if (chunkPos == null) {
            return List.of();
        }
        return getTrackedInChunk(chunkPos.x(), chunkPos.z());
    }

    public Collection<TrackedMachineState> getTrackedInChunk(int chunkX, int chunkZ) {
        long chunkKey = chunkKey(chunkX, chunkZ);
        synchronized (indexLock) {
            Long2ObjectOpenHashMap<TrackedMachineState> bucket = chunkIndex.get(chunkKey);
            if (bucket == null || bucket.isEmpty()) {
                return List.of();
            }
            return List.copyOf(bucket.values());
        }
    }

    public void removeBlockEntity(BlockPos pos) {
        if (pos == null) {
            return;
        }
        long posLong = pos.asLong();
        TrackedMachineState removed = byPos.remove(posLong);
        if (removed == null) {
            return;
        }
        long chunkKey = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        synchronized (indexLock) {
            Long2ObjectOpenHashMap<TrackedMachineState> bucket = chunkIndex.get(chunkKey);
            if (bucket != null) {
                bucket.remove(posLong);
                if (bucket.isEmpty()) {
                    chunkIndex.remove(chunkKey);
                }
            }
        }
    }

    public void removeChunk(int chunkX, int chunkZ) {
        long chunkKey = chunkKey(chunkX, chunkZ);
        synchronized (indexLock) {
            Long2ObjectOpenHashMap<TrackedMachineState> removed = chunkIndex.remove(chunkKey);
            if (removed != null) {
                for (long posKey : removed.keySet()) {
                    byPos.remove(posKey);
                }
            }
        }
    }

    @Override
    public void onClientTick(long clientTick) {
        this.currentClientTick = clientTick;
        processAmortizedTick(clientTick);
    }

    /**
     * Incrementally refreshes distance and LOD for a bounded slice of tracked machines
     * within {@link #maxUpdatesPerTick} and {@link #maxTickBudgetNanos}.
     *
     * @return number of tracked machines updated in this slice.
     */
    public int processAmortizedTick(long clientTick) {
        return processAmortizedTick(clientTick, null, null);
    }

    /**
     * Incrementally refreshes distance and LOD for a bounded slice of tracked machines
     * within {@link #maxUpdatesPerTick} and {@link #maxTickBudgetNanos}, optionally pruning
     * stale/removed entries where {@code validityPredicate} returns {@code false}.
     *
     * @return number of tracked machines updated or pruned in this slice.
     */
    public int processAmortizedTick(
        long clientTick,
        @Nullable Predicate<TrackedMachineState> validityPredicate,
        @Nullable Consumer<BlockPos> onPruned
    ) {
        this.currentClientTick = clientTick;
        int total;
        synchronized (indexLock) {
            total = roundRobinKeys.size();
        }
        if (total == 0) {
            return 0;
        }

        long startNanos = System.nanoTime();
        int processed = 0;
        int limit = Math.min(maxUpdatesPerTick, total);

        for (int i = 0; i < limit; i++) {
            if (i > 0 && (System.nanoTime() - startNanos) >= maxTickBudgetNanos) {
                break;
            }

            long posKey;
            synchronized (indexLock) {
                if (roundRobinKeys.isEmpty()) {
                    break;
                }
                if (roundRobinCursor >= roundRobinKeys.size()) {
                    roundRobinCursor = 0;
                }
                posKey = roundRobinKeys.get(roundRobinCursor);
                TrackedMachineState state = byPos.get(posKey);
                if (state == null) {
                    // Lazy compaction of removed entries in O(1) swap-remove.
                    int lastIdx = roundRobinKeys.size() - 1;
                    roundRobinKeys.set(roundRobinCursor, roundRobinKeys.get(lastIdx));
                    roundRobinKeys.remove(lastIdx);
                    continue;
                }
                roundRobinCursor++;
            }

            TrackedMachineState state = byPos.get(posKey);
            if (state == null) {
                continue;
            }

            BlockPos pos = state.pos();
            if (validityPredicate != null && !validityPredicate.test(state)) {
                removeBlockEntity(pos);
                if (onPruned != null) {
                    onPruned.accept(pos);
                }
                processed++;
                continue;
            }

            double dx = (pos.getX() + 0.5) - cameraX;
            double dy = (pos.getY() + 0.5) - cameraY;
            double dz = (pos.getZ() + 0.5) - cameraZ;
            double distanceSq = dx * dx + dy * dy + dz * dz;

            LodLevel newLod = lodManager.resolveLod(
                distanceSq,
                state.lodLevel(),
                state.whitelisted(),
                state.blacklisted()
            );
            int interval = adaptiveUpdateManager.getEffectiveIntervalTicks(newLod);

            TrackedMachineState refreshed = new TrackedMachineState(
                pos,
                state.blockEntityId(),
                state.modId(),
                state.category(),
                distanceSq,
                newLod,
                interval,
                state.lastVisualUpdateTick(),
                state.visibleInFrustum(),
                state.occluded(),
                state.whitelisted(),
                state.blacklisted()
            );
            putState(posKey, pos, refreshed);
            processed++;
        }

        return processed;
    }

    @Override
    public void clear() {
        synchronized (indexLock) {
            chunkIndex.clear();
            roundRobinKeys.clear();
            roundRobinCursor = 0;
        }
        byPos.clear();
    }

    public int getTrackedCount() {
        return byPos.size();
    }

    public int getChunkCount() {
        synchronized (indexLock) {
            return chunkIndex.size();
        }
    }

    private void putState(long posLong, BlockPos pos, TrackedMachineState state) {
        boolean isNew = byPos.put(posLong, state) == null;
        long chunkKey = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        synchronized (indexLock) {
            Long2ObjectOpenHashMap<TrackedMachineState> bucket = chunkIndex.get(chunkKey);
            if (bucket == null) {
                bucket = new Long2ObjectOpenHashMap<>();
                chunkIndex.put(chunkKey, bucket);
            }
            bucket.put(posLong, state);
            if (isNew) {
                roundRobinKeys.add(posLong);
            }
        }
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }

    private static boolean safeHasActiveAnimation(TechModAdapter adapter, BlockEntity blockEntity) {
        try {
            return adapter.hasActiveVisualAnimation(blockEntity);
        } catch (Throwable ignored) {
            return true;
        }
    }
}
