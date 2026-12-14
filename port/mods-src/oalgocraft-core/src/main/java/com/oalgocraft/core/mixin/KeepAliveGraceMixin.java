package com.oalgocraft.core.mixin;

import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * With ~400 mods a joining client spends 30-130 s building JEI (130 s measured with two clients and the server on one
 * PC) and does not answer the server's keep-alive in time;
 * vanilla kicks it after 15-30 s ("Timed out"). This keeps a pending keep-alive valid for a longer grace period
 * (default 300 s, system property {@code oalgocraft.keepAliveSeconds}). A late answer is still accepted because the
 * challenge id is unchanged while it is pending. Pair with {@code -Dneoforge.readTimeout=300} on the server.
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class KeepAliveGraceMixin {
    @Unique
    private static final long OALGOCRAFT$GRACE_MS =
            Math.max(15L, Long.getLong("oalgocraft.keepAliveSeconds", 300L)) * 1000L;

    @Shadow
    private long keepAliveTime;

    @Redirect(method = "keepConnectionAlive",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerCommonPacketListenerImpl;disconnect(Lnet/minecraft/network/chat/Component;)V"))
    private void oalgocraft$graceBeforeTimeout(ServerCommonPacketListenerImpl self, Component reason) {
        if (Util.getMillis() - this.keepAliveTime >= OALGOCRAFT$GRACE_MS) self.disconnect(reason);
    }
}
