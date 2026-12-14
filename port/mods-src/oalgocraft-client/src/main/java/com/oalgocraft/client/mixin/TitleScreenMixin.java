package com.oalgocraft.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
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

    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void oalgocraft$drawAgePanorama(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ci.cancel();
        TitleScreen screen = (TitleScreen) (Object) this;
        drawLayer(graphics, SKY, 1920, 0.0, 0L, screen.width, screen.height);
        long time = System.nanoTime() / 1_000_000L;
        drawLayer(graphics, FAR, 2880, 0.18, time, screen.width, screen.height);
        drawLayer(graphics, NEAR, 3840, 0.32, time, screen.width, screen.height);
    }

    private void drawLayer(GuiGraphicsExtractor graphics, Identifier texture, int textureWidth,
                           double parallax, long time, int screenWidth, int screenHeight) {
        int drawnWidth = Math.max(screenWidth, screenWidth * textureWidth / 1920);
        int overflow = drawnWidth - screenWidth;
        double phase = (time * 0.000035 * parallax) % (Math.PI * 2.0);
        int offset = (int) ((0.5 - Math.cos(phase) * 0.5) * overflow);
        graphics.blit(GuiPipeline.TEXTURED, texture, -offset, 0,
                0.0F, 0.0F, drawnWidth, screenHeight, textureWidth, 1080, textureWidth, 1080);
    }
}
