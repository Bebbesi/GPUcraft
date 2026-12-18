package com.oalgocraft.core.mixin;

import net.neoforged.neoforge.network.filters.GenericPacketSplitter;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.payload.SplitPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents a {@link NullPointerException} cascade in
 * {@link GenericPacketSplitter#handle(SplitPacketPayload, IPayloadContext)} when a trailing split
 * packet arrives after the channel handler has already been removed on disconnect (so
 * {@link IPayloadContext#channelHandlerContext()} is {@code null}). Does not fall back to the
 * channel pipeline because {@code neoforge:splitter} has already been removed.
 */
@Mixin(GenericPacketSplitter.class)
public abstract class GenericPacketSplitterMixin {
    @Inject(
            method = "handle(Lnet/neoforged/neoforge/network/payload/SplitPacketPayload;Lnet/neoforged/neoforge/network/handling/IPayloadContext;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oalgocraft$guardClosedChannel(
            SplitPacketPayload payload,
            IPayloadContext context,
            CallbackInfo ci
    ) {
        if (context == null || context.channelHandlerContext() == null) {
            ci.cancel();
        }
    }
}
