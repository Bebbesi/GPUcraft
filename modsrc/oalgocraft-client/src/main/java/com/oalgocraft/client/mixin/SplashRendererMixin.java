package com.oalgocraft.client.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.SplashRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The vanilla yellow splash text is anchored to the vanilla logo and would cover the OalgoCraft tagline. */
@Mixin(SplashRenderer.class)
public abstract class SplashRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void oalgocraft$hideSplash(GuiGraphics graphics, int screenWidth, Font font, int color, CallbackInfo ci) {
        ci.cancel();
    }
}
