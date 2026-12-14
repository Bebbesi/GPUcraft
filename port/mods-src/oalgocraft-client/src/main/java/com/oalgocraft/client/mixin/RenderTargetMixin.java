package com.oalgocraft.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Vanilla throws "Window 0x0 size out of bounds" when a render target is created with no size. Mods that build their
 * own targets from the window size while the game loads (Malum's ParallelWorldRenderer) crash the client that way when
 * the window is minimised or the screen is off; seen on a PC with no active screen. Clamping to 1x1 avoids the throw.
 */
@Mixin(RenderTarget.class)
public abstract class RenderTargetMixin {
    @ModifyVariable(method = "createBuffers", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int oalgocraft$minWidth(int width) {
        return Math.max(width, 1);
    }

    @ModifyVariable(method = "createBuffers", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int oalgocraft$minHeight(int height) {
        return Math.max(height, 1);
    }
}
