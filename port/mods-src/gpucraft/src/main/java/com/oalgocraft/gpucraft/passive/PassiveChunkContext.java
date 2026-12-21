package com.oalgocraft.gpucraft.passive;

import net.minecraft.world.level.ChunkPos;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coordinates Mode 2 passive chunk context across the server tick thread and {@code worldgen-worker} threads.
 *
 * <ul>
 *   <li>{@link #IS_INTERNAL_DISPATCH} marks GPUCraft's own {@code getChunkFuture} calls on the server thread
 *       so {@code ServerChunkCacheMixin} does not misclassify them as live player/external activity.</li>
 *   <li>{@link #ACTIVE_PASSIVE_CHUNKS} holds the bounded set (at most {@code maxInFlightGlobal}) of chunk
 *       coordinates currently being generated passively.</li>
 *   <li>{@link #IS_PASSIVE_WORKER} tags a {@code worldgen-worker} thread during passive chunk terrain/biome
 *       generation so {@code HybridUnisonDispatcher} routes maximum work to GPU with micro-batching.</li>
 * </ul>
 */
public final class PassiveChunkContext {
    private static final Set<Long> ACTIVE_PASSIVE_CHUNKS = ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<Boolean> IS_PASSIVE_WORKER = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> IS_INTERNAL_DISPATCH = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static volatile boolean passiveOnlySession;

    private PassiveChunkContext() {}

    public static void markChunkPassive(int cx, int cz) {
        ACTIVE_PASSIVE_CHUNKS.add(ChunkPos.pack(cx, cz));
    }

    public static void unmarkChunkPassive(int cx, int cz) {
        ACTIVE_PASSIVE_CHUNKS.remove(ChunkPos.pack(cx, cz));
    }

    public static boolean isPassiveChunk(ChunkPos pos) {
        return pos != null && ACTIVE_PASSIVE_CHUNKS.contains(pos.pack());
    }

    public static boolean isPassiveChunk(long packedPos) {
        return ACTIVE_PASSIVE_CHUNKS.contains(packedPos);
    }

    public static boolean isCurrentThreadPassive() {
        return Boolean.TRUE.equals(IS_PASSIVE_WORKER.get());
    }

    /**
     * True while Mode 2 passive pre-gen has chunks in flight on an idle server (0 players online,
     * zero live non-passive bursts/handoffs). Ensures neighbor halo proto-chunks and {@code BIOMES}
     * climate noise stacks triggered by passive pre-gen are accurately attributed to {@code gpuPassive}
     * and routed through passive GPU batching.
     */
    public static boolean isPassiveOnlySession() {
        return passiveOnlySession;
    }

    public static void setPassiveOnlySession(boolean active) {
        passiveOnlySession = active;
    }

    public static boolean isEffectivePassiveWorker() {
        return isCurrentThreadPassive() || passiveOnlySession;
    }

    public static boolean enterPassiveWorker(boolean passive) {
        boolean prev = Boolean.TRUE.equals(IS_PASSIVE_WORKER.get());
        IS_PASSIVE_WORKER.set(passive);
        return prev;
    }

    public static void exitPassiveWorker(boolean previous) {
        IS_PASSIVE_WORKER.set(previous);
    }

    public static boolean isInternalDispatch() {
        return Boolean.TRUE.equals(IS_INTERNAL_DISPATCH.get());
    }

    public static boolean enterInternalDispatch() {
        boolean prev = Boolean.TRUE.equals(IS_INTERNAL_DISPATCH.get());
        IS_INTERNAL_DISPATCH.set(Boolean.TRUE);
        return prev;
    }

    public static void exitInternalDispatch(boolean previous) {
        IS_INTERNAL_DISPATCH.set(previous);
    }

    public static void clear() {
        ACTIVE_PASSIVE_CHUNKS.clear();
        passiveOnlySession = false;
    }
}
