package com.oalgocraft.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Workaround for a NeoForge 26.4.0.32-beta ordering bug in {@link ClientPacketListener#handleLogin}:
 * {@code ClientHooks.firePlayerLogin} (pc 328) is invoked before
 * {@code player.setId(packet.playerId())} (pc 342). Assigning the entity ID right before the login
 * event runs lets listeners observe the real server-assigned ID without duplicating the subsequent
 * {@code ClientLevel.addEntity} call (pc 356). {@code Entity.setId(int)} is a plain field write and
 * is not overridden by {@link LocalPlayer}, so the vanilla call at pc 342 remains a harmless no-op.
 *
 * <p>{@code ClientPacketListener#handleRespawn} already calls {@code newPlayer.setId(oldPlayer.getId())}
 * (pc 347) before {@code ClientHooks.firePlayerRespawn} (pc 518) and needs no adjustment.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @WrapOperation(
            method = "handleLogin(Lnet/minecraft/network/protocol/game/ClientboundLoginPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/client/ClientHooks;firePlayerLogin(Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/network/Connection;)V"
            )
    )
    private void oalgocraft$assignPlayerIdBeforeLoginEvent(
            MultiPlayerGameMode gameMode,
            LocalPlayer player,
            Connection connection,
            Operation<Void> original,
            @Local(argsOnly = true) ClientboundLoginPacket packet
    ) {
        if (player != null && packet != null) {
            player.setId(packet.playerId());
        }
        original.call(gameMode, player, connection);
    }
}
