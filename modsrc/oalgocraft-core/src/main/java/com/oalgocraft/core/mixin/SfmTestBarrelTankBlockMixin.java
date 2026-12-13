package com.oalgocraft.core.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Super Factory Manager 4.34.0 registers its {@code sfm:test_barrel_tank} block entity type for the test barrel block
 * instead of the test barrel tank, so a test barrel tank (a developer block with no item) throws "Invalid block entity"
 * whenever anything looks at it: a client that came near one crashed, and every command on it fails. NeoForge refuses
 * to add the block to that type (different block class), so the block simply gets no block entity and does nothing
 * when used. {@link Pseudo}: without SFM the class is never loaded and this mixin does nothing.
 */
@Pseudo
@Mixin(targets = "ca.teamdman.sfm.common.block.TestBarrelTankBlock")
public abstract class SfmTestBarrelTankBlockMixin {
    @Inject(method = "newBlockEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void oalgocraft$noBlockEntity(BlockPos pos, BlockState state, CallbackInfoReturnable<BlockEntity> cir) {
        cir.setReturnValue(null);
    }

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void oalgocraft$noMenu(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
                                   CallbackInfoReturnable<InteractionResult> cir) {
        cir.setReturnValue(InteractionResult.PASS);
    }
}
