package com.oalgocraft.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.suggestions.AskServer;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Prevents {@code ClientboundCommandsPacket.createEntry} from throwing
 * {@link UnsupportedOperationException} when serializing server command trees containing legacy
 * raw Brigadier {@link SuggestionProvider} lambdas. Returns {@link AskServer#INSTANCE} so the
 * client requests tab-completions from the server.
 */
@Mixin(ClientboundCommandsPacket.class)
public abstract class ClientboundCommandsPacketMixin {
    @WrapOperation(
            method = "createEntry",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/suggestions/CustomSuggestion;unwrapOrThrow(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lnet/minecraft/commands/suggestions/CustomSuggestion;"
            )
    )
    private static CustomSuggestion oalgocraft$unwrapOrAskServer(
            SuggestionProvider<?> provider,
            Operation<CustomSuggestion> original
    ) {
        if (provider instanceof CustomSuggestion.BrigadierWrapper<?>) {
            return original.call(provider);
        }
        return AskServer.INSTANCE;
    }
}
