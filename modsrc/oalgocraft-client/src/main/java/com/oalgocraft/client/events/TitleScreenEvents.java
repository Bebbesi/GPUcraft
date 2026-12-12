package com.oalgocraft.client.events;

import com.oalgocraft.client.OalgoCraftClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.concurrent.atomic.AtomicBoolean;

@EventBusSubscriber(modid = OalgoCraftClient.MOD_ID, value = Dist.CLIENT)
public final class TitleScreenEvents {
    private static final AtomicBoolean STARTUP_SOUND_PLAYED = new AtomicBoolean(false);
    private static final ResourceLocation LOGO = ResourceLocation.fromNamespaceAndPath(
            OalgoCraftClient.MOD_ID, "textures/gui/title/logo.png");

    private TitleScreenEvents() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof TitleScreen
                && STARTUP_SOUND_PLAYED.compareAndSet(false, true)) {
            com.mojang.logging.LogUtils.getLogger().info("[oalgocraft_client] playing startup sound oalgocraft_client:pegi18 (once per launch)");
            event.getScreen().getMinecraft().getSoundManager().play(
                    SimpleSoundInstance.forUI(OalgoCraftClient.STARTUP_SOUND, 1.0F, 1.0F) /* pitch, volume: the 2-arg overload plays at 25% */);
        }
    }

    @SubscribeEvent
    public static void onTitleRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen)) return;
        GuiGraphics graphics = event.getGuiGraphics();
        // Fit logo + tagline into the band above the first vanilla button (y = height / 4 + 48) at any GUI scale.
        int buttonsTop = screen.height / 4 + 48;
        int band = Math.max(30, buttonsTop - 6 - 12 - 4);
        // Keep clear of the corner buttons other mods add to the title screen (about 130 GUI px on each side).
        int logoWidth = Math.min(Math.min(520, screen.width - 2 * 135), band * 1300 / 180);
        int logoHeight = logoWidth * 180 / 1300;
        int logoY = Math.max(4, (buttonsTop - 12 - 4 - logoHeight) / 2);
        graphics.blit(LOGO, (screen.width - logoWidth) / 2, logoY, logoWidth, logoHeight,
                0.0F, 0.0F, 1300, 180, 1300, 180);
        graphics.drawCenteredString(screen.getMinecraft().font,
                "A JOURNEY THROUGH SIXTEEN AGES", screen.width / 2, logoY + logoHeight + 3, 0xFFE9C77A);
    }
}
