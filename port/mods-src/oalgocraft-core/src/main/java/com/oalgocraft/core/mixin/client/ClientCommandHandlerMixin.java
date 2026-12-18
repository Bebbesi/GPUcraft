package com.oalgocraft.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.oalgocraft.core.commands.LegacySuggestionAdapter;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.neoforged.neoforge.client.ClientCommandHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Prevents {@code ClientCommandHandler.lambda$mergeServerCommands$1} from aborting client login
 * with {@link UnsupportedOperationException} when a mod registers a client command argument using
 * a raw Brigadier {@link SuggestionProvider} instead of MC 26.4's sealed {@link CustomSuggestion}.
 */
@Mixin(ClientCommandHandler.class)
public abstract class ClientCommandHandlerMixin {
    @WrapOperation(
            method = "lambda$mergeServerCommands$1",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/suggestions/CustomSuggestion;unwrapOrThrow(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lnet/minecraft/commands/suggestions/CustomSuggestion;"
            )
    )
    private static CustomSuggestion oalgocraft$unwrapOrAdaptSuggestion(
            SuggestionProvider<?> provider,
            Operation<CustomSuggestion> original
    ) {
        if (provider == null) {
            return LegacySuggestionAdapter.EMPTY;
        }
        if (provider instanceof CustomSuggestion.BrigadierWrapper<?>) {
            return original.call(provider);
        }
        return LegacySuggestionAdapter.wrap(provider);
    }
}
