package com.techoptimizer.tracking;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.concurrent.ConcurrentHashMap;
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

    private final ConcurrentHashMap<Long, CachedEntry<S>> byPos = new ConcurrentHashMap<>();
    private final Long2ObjectOpenHashMap<Long2ObjectOpenHashMap<CachedEntry<S>>> chunkIndex =
        new Long2ObjectOpenHashMap<>();
    private final Object indexLock = new Object();

    /**
     * Returns the cached render state if present, {@code hasBreakProgress} is false,
     * and the {@code blockEntityType} matches; otherwise invalidates any stale entry
     * and returns {@code null}.
     */
    public @Nullable S get(BlockPos pos, @Nullable Object expectedType, boolean hasBreakProgress) {
        if (pos == null) {
            return null;
        }
        if (hasBreakProgress) {
            invalidate(pos);
            return null;
        }
        long posLong = pos.asLong();
        CachedEntry<S> entry = byPos.get(posLong);
        if (entry == null) {
            return null;
        }
        if (expectedType != null && entry.blockEntityType() != null && entry.blockEntityType() != expectedType) {
            invalidate(pos);
            return null;
        }
        return entry.state();
    }

    public void put(BlockPos pos, S state, @Nullable Object blockEntityType) {
        if (pos == null || state == null) {
            return;
        }
        long posLong = pos.asLong();
        CachedEntry<S> entry = new CachedEntry<>(state, blockEntityType);
        byPos.put(posLong, entry);
        long chunkKey = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        synchronized (indexLock) {
            Long2ObjectOpenHashMap<CachedEntry<S>> bucket = chunkIndex.get(chunkKey);
            if (bucket == null) {
                bucket = new Long2ObjectOpenHashMap<>();
                chunkIndex.put(chunkKey, bucket);
            }
            bucket.put(posLong, entry);
        }
    }

    public void invalidate(BlockPos pos) {
        if (pos == null) {
            return;
        }
        long posLong = pos.asLong();
        if (byPos.remove(posLong) == null) {
            return;
        }
        long chunkKey = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        synchronized (indexLock) {
            Long2ObjectOpenHashMap<CachedEntry<S>> bucket = chunkIndex.get(chunkKey);
            if (bucket != null) {
                bucket.remove(posLong);
                if (bucket.isEmpty()) {
                    chunkIndex.remove(chunkKey);
                }
            }
        }
    }

    public void invalidateChunk(int chunkX, int chunkZ) {
        long chunkKey = chunkKey(chunkX, chunkZ);
        synchronized (indexLock) {
            Long2ObjectOpenHashMap<CachedEntry<S>> removed = chunkIndex.remove(chunkKey);
            if (removed != null) {
                for (long posKey : removed.keySet()) {
                    byPos.remove(posKey);
                }
            }
        }
    }

    public void clear() {
        synchronized (indexLock) {
            chunkIndex.clear();
        }
        byPos.clear();
    }

    public int size() {
        return byPos.size();
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }
}
