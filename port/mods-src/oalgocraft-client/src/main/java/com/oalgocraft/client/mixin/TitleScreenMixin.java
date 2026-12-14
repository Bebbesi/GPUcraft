package com.oalgocraft.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    private static final Identifier SKY = Identifier.fromNamespaceAndPath(
            "oalgocraft_client", "textures/gui/title/sky.png");
    private static final Identifier FAR = Identifier.fromNamespaceAndPath(
            "oalgocraft_client", "textures/gui/title/far.png");
    private static final Identifier NEAR = Identifier.fromNamespaceAndPath(
            "oalgocraft_client", "textures/gui/title/near.png");
    @Unique
    private static final long OALGOCRAFT$START_NANOS = System.nanoTime();

    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void oalgocraft$drawAgePanorama(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ci.cancel();
        TitleScreen screen = (TitleScreen) (Object) this;
        double elapsedMs = (System.nanoTime() - OALGOCRAFT$START_NANOS) * 1.0e-6;
        oalgocraft$drawLayer(graphics, SKY, 1920, 0.0, 0.0, screen.width, screen.height);
        oalgocraft$drawLayer(graphics, FAR, 2880, 0.18, elapsedMs, screen.width, screen.height);
        oalgocraft$drawLayer(graphics, NEAR, 3840, 0.32, elapsedMs, screen.width, screen.height);
    }

    @Unique
    private void oalgocraft$drawLayer(GuiGraphicsExtractor graphics, Identifier texture, int textureWidth,
                                      double parallax, double elapsedMs, int screenWidth, int screenHeight) {
        // Pan via UV offset over exactly screenWidth pixels to avoid off-screen overdraw on Vulkan.
        int maxU = Math.max(0, textureWidth - 1920);
        double phase = (elapsedMs * 0.000035 * parallax) % (Math.PI * 2.0);
        float u = (float) ((0.5 - Math.cos(phase) * 0.5) * maxU);
        graphics.blit(GuiPipeline.TEXTURED, texture, 0, 0,
                u, 0.0F, screenWidth, screenHeight, 1920, 1080, textureWidth, 1080);
    }
}
