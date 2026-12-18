package com.oalgocraft.core.mixin.client;

import net.neoforged.neoforge.client.event.ConfigureMainRenderTargetEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Workaround for NeoForge 26.4.0.32-beta's incomplete stencil port: when a mod calls
 * {@link ConfigureMainRenderTargetEvent#enableStencil()}, {@code ClientHooks.instantiateMainTarget}
 * allocates the main depth target as {@code D32_FLOAT_S8_UINT} (or {@code D24_UNORM_S8_UINT}),
 * while vanilla {@code RenderPassLayouts} hardcode {@code D32_FLOAT}, causing an
 * {@link IllegalArgumentException} on the first rendered frame. Suppressing {@code enableStencil()}
 * keeps {@code MainTarget} on {@code D32_FLOAT} and ensures
 * {@link ConfigureMainRenderTargetEvent#isStencilEnabled()} reports {@code false}.
 */
@Mixin(ConfigureMainRenderTargetEvent.class)
public abstract class ConfigureMainRenderTargetEventMixin {
    @Unique
    private static final Logger OALGOCRAFT$LOG = LoggerFactory.getLogger("oalgocraft-core");
    @Unique
    private static final AtomicBoolean OALGOCRAFT$LOGGED = new AtomicBoolean();

    @Inject(method = "enableStencil()V", at = @At("HEAD"), cancellable = true)
    private void oalgocraft$disableMainTargetStencil(CallbackInfo ci) {
        if (OALGOCRAFT$LOGGED.compareAndSet(false, true)) {
            OALGOCRAFT$LOG.info(
                    "[oalgocraft] Disabled main render target stencil (suppressed ConfigureMainRenderTargetEvent.enableStencil()) for NeoForge 26.4 compatibility"
            );
        }
        ci.cancel();
    }
}
