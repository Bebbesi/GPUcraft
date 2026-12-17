package com.oalgocraft.core.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create Propulsion 2.1: when a chunk with an RCS thruster unloads, the thruster's redstone-link behaviour leaves the
 * link network, which sets its received strength and calls {@code refreshPower()}. That reads the redstone signal of
 * the neighbouring blocks, which loads chunks synchronously while the server is unloading them; with thrusters in
 * those chunks it never ends. On the test server, "stop" hung for good at "Saving worlds" (thread dump 2026-12-13:
 * ChunkMap.processUnloads -> SmartBlockEntity.setRemoved -> VectorRedstoneLinkBehaviour.unload -> refreshPower ->
 * getSignal -> ServerChunkCache.getChunk). Create's SmartBlockEntity.setRemoved marks the block entity removed before it
 * unloads the behaviours, so a removed thruster simply skips the refresh. {@link Pseudo}: without Propulsion it does
 * nothing.
 */
@Pseudo
@Mixin(targets = "dev.propulsionteam.propulsionsimulated.content.thruster.rcs_thruster.RcsThrusterBlockEntity")
public abstract class PropulsionRcsThrusterUnloadMixin {
    @Inject(method = "refreshPower", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void oalgocraft$skipWhenRemoved(CallbackInfo ci) {
        if (((Object) this) instanceof BlockEntity be && be.isRemoved()) {
            ci.cancel();
        }
    }
}
