package com.techoptimizer.tracking;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * Spatial cache for extracted {@code BlockEntityRenderState} instances keyed by
 * {@link BlockPos#asLong()} and indexed by chunk for O(1) chunk-unload eviction.
 * <p>
 * Used on throttled {@code LOD1}..{@code LOD3} frames so machines reuse their last
 * extracted render state instead of returning {@code null} and flickering/disappearing.
 */
public final class RenderStateCache<S> {
    public record CachedEntry<S>(S state, @Nullable Object blockEntityType) {
    }

    private static final class Slot<S> {
        S state;
        @Nullable Object blockEntityType;

        Slot(S state, @Nullable Object blockEntityType) {
            this.state = state;
            this.blockEntityType = blockEntityType;
        }
    }

    private final Long2ObjectOpenHashMap<Slot<S>> byPos = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<LongOpenHashSet> chunkIndex = new Long2ObjectOpenHashMap<>();
    private final Object indexLock = new Object();
    private volatile int cachedSize;

    /**
     * Returns the cached render state if present, {@code hasBreakProgress} is false,
     * and the {@code blockEntityType} matches; otherwise invalidates any stale entry
     * and returns {@code null}.
     */
    public @Nullable S get(BlockPos pos, @Nullable Object expectedType, boolean hasBreakProgress) {
        if (pos == null || cachedSize == 0) {
            return null;
        }
        return get(pos.asLong(), expectedType, hasBreakProgress);
    }

    public @Nullable S get(long posLong, @Nullable Object expectedType, boolean hasBreakProgress) {
        if (cachedSize == 0) {
            return null;
        }
        if (hasBreakProgress) {
            invalidate(posLong);
            return null;
        }
        synchronized (indexLock) {
            Slot<S> slot = byPos.get(posLong);
            if (slot == null) {
                return null;
            }
            if (expectedType != null && slot.blockEntityType != null && slot.blockEntityType != expectedType) {
                removeLocked(posLong);
                return null;
            }
            return slot.state;
        }
    }

    public void put(BlockPos pos, S state, @Nullable Object blockEntityType) {
        if (pos == null || state == null) {
            return;
        }
        put(pos.asLong(), pos.getX() >> 4, pos.getZ() >> 4, state, blockEntityType);
    }

    public void put(long posLong, S state, @Nullable Object blockEntityType) {
        if (state == null) {
            return;
        }
        put(posLong, BlockPos.getX(posLong) >> 4, BlockPos.getZ(posLong) >> 4, state, blockEntityType);
    }

    private void put(long posLong, int chunkX, int chunkZ, S state, @Nullable Object blockEntityType) {
        long chunkKey = chunkKey(chunkX, chunkZ);
        synchronized (indexLock) {
            Slot<S> existing = byPos.get(posLong);
            if (existing != null) {
                existing.state = state;
                existing.blockEntityType = blockEntityType;
                return;
            }
            byPos.put(posLong, new Slot<>(state, blockEntityType));
            LongOpenHashSet bucket = chunkIndex.get(chunkKey);
            if (bucket == null) {
                bucket = new LongOpenHashSet();
                chunkIndex.put(chunkKey, bucket);
            }
            bucket.add(posLong);
            cachedSize = byPos.size();
        }
    }

    public void invalidate(BlockPos pos) {
        if (pos == null || cachedSize == 0) {
            return;
        }
        invalidate(pos.asLong());
    }

    public void invalidate(long posLong) {
        if (cachedSize == 0) {
            return;
        }
        synchronized (indexLock) {
            removeLocked(posLong);
        }
    }

    private void removeLocked(long posLong) {
        if (byPos.remove(posLong) == null) {
            return;
        }
        long chunkKey = chunkKey(BlockPos.getX(posLong) >> 4, BlockPos.getZ(posLong) >> 4);
        LongOpenHashSet bucket = chunkIndex.get(chunkKey);
        if (bucket != null) {
            bucket.remove(posLong);
            if (bucket.isEmpty()) {
                chunkIndex.remove(chunkKey);
            }
        }
        cachedSize = byPos.size();
    }

    public void invalidateChunk(int chunkX, int chunkZ) {
        if (cachedSize == 0) {
            return;
        }
        long chunkKey = chunkKey(chunkX, chunkZ);
        synchronized (indexLock) {
            LongOpenHashSet removed = chunkIndex.remove(chunkKey);
            if (removed != null) {
                for (var it = removed.longIterator(); it.hasNext(); ) {
                    byPos.remove(it.nextLong());
                }
                cachedSize = byPos.size();
            }
        }
    }

    public void clear() {
        synchronized (indexLock) {
            chunkIndex.clear();
            byPos.clear();
            cachedSize = 0;
        }
    }

    public int size() {
        return cachedSize;
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }
}
