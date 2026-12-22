package com.oalgocraft.gpucraft.passive;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.mixin.ServerChunkCacheAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.concurrent.CompletableFuture;

/**
 * Non-blocking asynchronous chunk request & ticket lifecycle helper for MC 26.4.
 *
 * <p>In MC 26.4, {@link ServerChunkCache#getChunkFuture(int, int, ChunkStatus, boolean)} executes
 * {@code mainThreadProcessor.managedBlock(fut::isDone)} whenever called on the server main thread,
 * blocking the server tick indefinitely if a {@code Worker-Main} generation task throws or stalls
 * and triggering a 180s {@code ServerWatchdog} crash.
 *
 * <p>This helper instead pairs an explicit, non-persisting, non-expiring loading-only {@link TicketType}
 * (radius 0 -> {@code FullChunkStatus.FULL}) with {@link ServerChunkCacheAccessor#gpucraft$getChunkFutureMainThread},
 * returning the asynchronous {@link CompletableFuture} immediately without blocking the server thread.
 * Callers must release the ticket via {@link #releaseChunkTicket} on completion, timeout, or shutdown.
 */
public final class NonBlockingChunkTickets {
    /** Non-persisting, non-expiring, loading-only ticket (no simulation/ticking overhead) for Mode 2 passive pregen. */
    public static final TicketType PASSIVE_PREGEN_TICKET =
            new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING);

    /** Non-persisting, non-expiring, loading-only ticket for Mode 1 manual {@code /gpucraft pregen}. */
    public static final TicketType MANUAL_PREGEN_TICKET =
            new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING);

    private NonBlockingChunkTickets() {
    }

    /**
     * Dispatches asynchronous {@link ChunkStatus#FULL} generation on the server main thread without
     * blocking. If {@code getChunkFutureMainThread} throws synchronously, the newly added ticket is
     * immediately removed before rethrowing.
     */
    public static CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunkNonBlocking(
            ServerLevel level, int cx, int cz, TicketType ticketType
    ) {
        ServerChunkCache cache = level.getChunkSource();
        ChunkPos pos = new ChunkPos(cx, cz);
        boolean prev = PassiveChunkContext.enterInternalDispatch();
        boolean ticketAdded = false;
        try {
            cache.addTicketWithRadius(ticketType, pos, 0);
            ticketAdded = true;
            return ((ServerChunkCacheAccessor) cache)
                    .gpucraft$getChunkFutureMainThread(cx, cz, ChunkStatus.FULL, true);
        } catch (RuntimeException ex) {
            if (ticketAdded) {
                removeTicketQuietly(cache, pos, ticketType);
            }
            throw ex;
        } finally {
            PassiveChunkContext.exitInternalDispatch(prev);
        }
    }

    /**
     * Releases a previously acquired loading ticket. Always marshals {@code TicketStorage} mutation
     * onto the server main thread when invoked from a worker completion thread.
     */
    public static void releaseChunkTicket(ServerLevel level, int cx, int cz, TicketType ticketType) {
        if (level == null) {
            return;
        }
        ServerChunkCache cache = level.getChunkSource();
        ChunkPos pos = new ChunkPos(cx, cz);
        MinecraftServer server = level.getServer();
        if (server == null || server.isSameThread()) {
            removeTicketQuietly(cache, pos, ticketType);
        } else {
            server.execute(() -> removeTicketQuietly(cache, pos, ticketType));
        }
    }

    private static void removeTicketQuietly(ServerChunkCache cache, ChunkPos pos, TicketType ticketType) {
        boolean prev = PassiveChunkContext.enterInternalDispatch();
        try {
            cache.removeTicketWithRadius(ticketType, pos, 0);
        } catch (RuntimeException ex) {
            GpuCraft.LOG.debug("GPUCraft ignored ticket release failure at ({},{}): {}",
                    pos.x(), pos.z(), ex.getMessage());
        } finally {
            PassiveChunkContext.exitInternalDispatch(prev);
        }
    }
}
