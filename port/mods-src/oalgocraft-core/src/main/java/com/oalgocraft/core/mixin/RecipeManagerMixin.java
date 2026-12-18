package com.oalgocraft.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.oalgocraft.core.resources.RecipeWarnFilter;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Downgrades the misleading empty-ingredient {@code WARN} in
 * {@code RecipeManager.lambda$finalizeRecipeLoading$1} to {@code DEBUG} for non-vanilla custom
 * recipe types that intentionally return {@code PlacementInfo.NOT_PLACEABLE}, without altering
 * recipe-book collection or {@code Recipe.isSpecial()} behavior.
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @WrapOperation(
            method = "lambda$finalizeRecipeLoading$1",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;)V",
                    remap = false
            )
    )
    private static void oalgocraft$suppressExpectedNotPlaceableWarn(
            Logger logger,
            String format,
            Object recipeId,
            Operation<Void> original,
            @Local(argsOnly = true) RecipeHolder<?> holder
    ) {
        if (holder != null && RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(holder.value())) {
            logger.debug(format, recipeId);
            return;
        }
        original.call(logger, format, recipeId);
    }
}
