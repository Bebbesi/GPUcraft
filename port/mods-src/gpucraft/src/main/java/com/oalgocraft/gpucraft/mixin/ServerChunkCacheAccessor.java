package com.oalgocraft.gpucraft.mixin;

import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.concurrent.CompletableFuture;

/**
 * Exposes {@link ServerChunkCache#getChunkFutureMainThread(int, int, ChunkStatus, boolean)} so
 * GPUCraft can dispatch asynchronous chunk generation on the server main thread without invoking
 * {@code ServerChunkCache.getChunkFuture(...)}'s blocking {@code managedBlock(fut::isDone)} loop.
 */
@Mixin(ServerChunkCache.class)
public interface ServerChunkCacheAccessor {
    @Invoker("getChunkFutureMainThread")
    CompletableFuture<ChunkResult<ChunkAccess>> gpucraft$getChunkFutureMainThread(
            int chunkX, int chunkZ, ChunkStatus status, boolean load);
}
