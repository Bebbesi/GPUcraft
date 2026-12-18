package com.oalgocraft.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.oalgocraft.core.commands.LegacySuggestionAdapter;
import net.minecraft.commands.suggestions.CustomSuggestion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Prevents {@code SuggestionBox$SuggestionNodeConverter.convert(SuggestionProvider)} from throwing
 * {@link UnsupportedOperationException} on legacy raw Brigadier {@link SuggestionProvider} lambdas.
 * Registered in common {@code mixins} because {@code SuggestionBox} is also used on dedicated
 * servers ({@code ServerCommandSuggestionsProvider}, {@code ConsoleCommandCompleter}).
 */
@Mixin(targets = "net.minecraft.commands.SuggestionBox$SuggestionNodeConverter")
public abstract class SuggestionBoxMixin {
    @WrapOperation(
            method = "convert(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lcom/mojang/brigadier/suggestion/SuggestionProvider;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/suggestions/CustomSuggestion;castOrThrow(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lnet/minecraft/commands/suggestions/CustomSuggestion$BrigadierWrapper;"
            )
    )
    private <T> CustomSuggestion.BrigadierWrapper<T> oalgocraft$castOrWrapSuggestion(
            SuggestionProvider<T> provider,
            Operation<CustomSuggestion.BrigadierWrapper<T>> original
    ) {
        if (provider instanceof CustomSuggestion.BrigadierWrapper<?>) {
            return original.call(provider);
        }
        return LegacySuggestionAdapter.wrapToBrigadier(provider);
    }
}
