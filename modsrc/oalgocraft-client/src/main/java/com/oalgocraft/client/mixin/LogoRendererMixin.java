package com.oalgocraft.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On the title screen the OalgoCraft logo replaces the vanilla "Minecraft" logo and its edition badge. */
@Mixin(LogoRenderer.class)
public abstract class LogoRendererMixin {
    @Inject(method = "renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IFI)V", at = @At("HEAD"), cancellable = true)
    private void oalgocraft$hideVanillaLogo(GuiGraphics graphics, int screenWidth, float alpha, int y, CallbackInfo ci) {
        if (Minecraft.getInstance().screen instanceof TitleScreen) ci.cancel();
    }
}
