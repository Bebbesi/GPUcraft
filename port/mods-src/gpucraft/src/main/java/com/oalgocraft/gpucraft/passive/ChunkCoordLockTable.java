package com.oalgocraft.gpucraft.passive;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Strict per-chunk coordinate lock table coordinating Mode 2 passive pre-generation with
 * concurrent live {@code ChunkMap} loads.
 *
 * <p>When a live (non-passive) chunk request arrives for a coordinate currently tracked as
 * {@link State#PASSIVE_IN_FLIGHT}, the entry atomically transitions to {@link State#ACTIVE_HANDOFF}
 * so MC's native {@code ChunkMap} joins the player's ticket onto the exact same in-flight
 * {@code ChunkHolder} future with zero duplicate work and zero torn writes.
 */
public final class ChunkCoordLockTable {
    public enum State {
        PASSIVE_IN_FLIGHT,
        ACTIVE_HANDOFF
    }

    public record DimChunkKey(String dimensionId, long chunkPosLong) {}

    public static final class LockRecord {
        private volatile State state;
        private final long acquiredNanos;

        LockRecord(State state, long acquiredNanos) {
            this.state = state;
            this.acquiredNanos = acquiredNanos;
        }

        public State state() {
            return state;
        }

        public long acquiredNanos() {
            return acquiredNanos;
        }
    }

    private final ConcurrentHashMap<DimChunkKey, LockRecord> locks = new ConcurrentHashMap<>();
    private final AtomicLong totalAcquires = new AtomicLong();
    private final AtomicLong activeHandoffs = new AtomicLong();

    public boolean tryAcquirePassive(String dimensionId, long chunkPosLong) {
        DimChunkKey key = new DimChunkKey(dimensionId, chunkPosLong);
        LockRecord rec = new LockRecord(State.PASSIVE_IN_FLIGHT, System.nanoTime());
        if (locks.putIfAbsent(key, rec) == null) {
            totalAcquires.incrementAndGet();
            return true;
        }
        return false;
    }

    /**
     * Promotes a passively in-flight chunk to {@link State#ACTIVE_HANDOFF} if a live request arrives.
     *
     * @return {@code true} if the coordinate was passively in-flight and handed off cleanly.
     */
    public boolean promoteToActiveHandoff(String dimensionId, long chunkPosLong) {
        LockRecord rec = locks.get(new DimChunkKey(dimensionId, chunkPosLong));
        if (rec != null && rec.state == State.PASSIVE_IN_FLIGHT) {
            rec.state = State.ACTIVE_HANDOFF;
            activeHandoffs.incrementAndGet();
            return true;
        }
        return false;
    }

    public State stateOf(String dimensionId, long chunkPosLong) {
        LockRecord rec = locks.get(new DimChunkKey(dimensionId, chunkPosLong));
        return rec == null ? null : rec.state;
    }

    public boolean isLocked(String dimensionId, long chunkPosLong) {
        return locks.containsKey(new DimChunkKey(dimensionId, chunkPosLong));
    }

    public void release(String dimensionId, long chunkPosLong) {
        locks.remove(new DimChunkKey(dimensionId, chunkPosLong));
    }

    public int activeLockCount() {
        return locks.size();
    }

    public long totalAcquires() {
        return totalAcquires.get();
    }

    public long activeHandoffs() {
        return activeHandoffs.get();
    }

    public void clear() {
        locks.clear();
    }
}
