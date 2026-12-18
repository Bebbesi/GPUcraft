package com.oalgocraft.core.mixin.client;

import com.mojang.renderpearl.api.GpuFormat;
import net.neoforged.neoforge.client.ClientHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Companion to {@link ConfigureMainRenderTargetEventMixin} for NeoForge 26.4.0.32-beta's
 * incomplete stencil port. Mods that create their own offscreen {@code TextureTarget} (such as
 * Point Blank's {@code AuxLevelRenderer} PiP scope target) call
 * {@link ClientHooks#getStencilFormat()} directly and then swap it into
 * {@code GameRenderer.mainRenderTarget} during {@code renderLevel()}. Returning
 * {@link GpuFormat#D32_FLOAT} keeps those targets compatible with vanilla
 * {@code RenderPassLayouts.COLOR_DEPTH} while callers that guard {@code clearStencilTexture} with
 * {@link GpuFormat#hasStencilAspect()} safely skip the stencil clear.
 */
@Mixin(ClientHooks.class)
public abstract class ClientHooksMixin {
    @Unique
    private static final Logger OALGOCRAFT$LOG = LoggerFactory.getLogger("oalgocraft-core");
    @Unique
    private static final AtomicBoolean OALGOCRAFT$LOGGED = new AtomicBoolean();

    @Inject(method = "getStencilFormat()Lcom/mojang/renderpearl/api/GpuFormat;", at = @At("HEAD"), cancellable = true)
    private static void oalgocraft$useDepthOnlyStencilFormat(CallbackInfoReturnable<GpuFormat> cir) {
        if (OALGOCRAFT$LOGGED.compareAndSet(false, true)) {
            OALGOCRAFT$LOG.info(
                    "[oalgocraft] Returning GpuFormat.D32_FLOAT from ClientHooks.getStencilFormat() for NeoForge 26.4 compatibility"
            );
        }
        cir.setReturnValue(GpuFormat.D32_FLOAT);
    }
}
