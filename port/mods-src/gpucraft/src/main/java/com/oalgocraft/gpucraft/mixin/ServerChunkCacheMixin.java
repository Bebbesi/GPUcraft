package com.oalgocraft.gpucraft.mixin;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.passive.PassiveChunkContext;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/**
 * Observes live (non-GPUCraft) chunk requests to promote matching Mode 2 passive locks to
 * {@code ACTIVE_HANDOFF} and trigger instant yield under live chunk bursts.
 */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheMixin {
    @Shadow
    @Final
    public ServerLevel level;

    @Inject(method = "getChunkFutureMainThread", at = @At("HEAD"))
    private void gpucraft$observeLiveChunkFuture(
            int chunkX, int chunkZ, ChunkStatus status, boolean load,
            CallbackInfoReturnable<CompletableFuture<ChunkResult<ChunkAccess>>> cir
    ) {
        if (load && !PassiveChunkContext.isInternalDispatch() && this.level != null) {
            GpuCraft.PASSIVE.onLiveChunkRequest(this.level.dimension().identifier().toString(), chunkX, chunkZ);
        }
    }

    @Inject(method = "addTicket(Lnet/minecraft/server/level/Ticket;Lnet/minecraft/world/level/ChunkPos;)V", at = @At("HEAD"))
    private void gpucraft$observeLiveTicket(Ticket ticket, ChunkPos pos, CallbackInfo ci) {
        if (pos != null && !PassiveChunkContext.isInternalDispatch() && this.level != null) {
            GpuCraft.PASSIVE.onLiveChunkRequest(this.level.dimension().identifier().toString(), pos.x(), pos.z());
        }
    }
}
