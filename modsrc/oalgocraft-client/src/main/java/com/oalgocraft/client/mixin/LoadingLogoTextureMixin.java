package com.oalgocraft.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

/**
 * Lets resource packs replace the loading-screen logo.
 *
 * <p>Vanilla's {@code LoadingOverlay.LogoTexture#getTextureImage} ignores the resource manager it is given and reads
 * {@code textures/gui/title/mojangstudios.png} straight from the vanilla jar, so the OalgoCraft-UI pack's wordmark
 * could never show. The texture is loaded once at startup (when the manager is still empty, so nothing is found
 * here and vanilla's code runs) and again on every resource reload with the full manager: from then on the
 * top-priority pack's image is used. Any read error falls back to vanilla's own loading.
 */
@Mixin(targets = "net.minecraft.client.gui.screens.LoadingOverlay$LogoTexture")
public abstract class LoadingLogoTextureMixin extends SimpleTexture {   // extends the target's superclass to see the protected TextureImage
    private LoadingLogoTextureMixin(ResourceLocation location) {
        super(location);   // never called: mixin classes are not instantiated
    }

    private static final ResourceLocation OALGOCRAFT$LOGO =
            ResourceLocation.withDefaultNamespace("textures/gui/title/mojangstudios.png");

    @Inject(method = "getTextureImage", at = @At("HEAD"), cancellable = true)
    private void oalgocraft$readFromResourcePacks(ResourceManager resourceManager,
                                                  CallbackInfoReturnable<SimpleTexture.TextureImage> cir) {
        Optional<Resource> resource = resourceManager.getResource(OALGOCRAFT$LOGO);
        if (resource.isEmpty()) return;
        try (InputStream stream = resource.get().open()) {
            cir.setReturnValue(new SimpleTexture.TextureImage(new TextureMetadataSection(true, true), NativeImage.read(stream)));
        } catch (IOException ignored) {
            // leave it to vanilla, which reports its own error
        }
    }
}
