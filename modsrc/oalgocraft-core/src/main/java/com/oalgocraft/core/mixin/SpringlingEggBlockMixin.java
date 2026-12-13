package com.oalgocraft.core.mixin;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Species 4.1: the lower half of a Springling egg reads its hatch stage from the block above on every scheduled tick.
 * If the upper half is gone (moved by a contraption, blown up, or never placed, as with {@code /setblock}), that block
 * has no "hatch" property and the exception crashes the server (reproduced on the test server). A missing upper half
 * now counts as hatch stage 0. {@link Pseudo}: nothing happens if Species is removed.
 */
@Pseudo
@Mixin(targets = "com.ninni.species.server.block.SpringlingEggBlock")
public abstract class SpringlingEggBlockMixin {
    @Shadow @Final
    public static IntegerProperty HATCH;

    @Inject(method = "getHatchLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void oalgocraft$missingHalf(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (!state.hasProperty(HATCH)) cir.setReturnValue(0);
    }
}
