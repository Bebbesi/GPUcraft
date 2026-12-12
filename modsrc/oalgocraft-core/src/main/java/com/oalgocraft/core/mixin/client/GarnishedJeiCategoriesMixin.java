package com.oalgocraft.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Garnished 2.1.9.2: {@code GarnishedJEI.loadCategories} builds the 17 Garnished categories (fan freezing plus the 16
 * dye-blowing ones), registers them itself with {@code registration.addRecipeCategories(...)} (GarnishedJEI.java:112)
 * and stores them in {@code categories}; {@code registerCategories} then calls {@code loadCategories} and registers the
 * very same list a second time (GarnishedJEI.java:159). JEI refuses the first one again ("Tried to register a recipe
 * type garnished:freezing ... but there is already one registered with the same UID") and logs "Caught an error from
 * mod plugin ... garnished:jei_plugin" on every client start. No other mod registers that UID: no other jar's JEI
 * classes even contain the string "garnished". The second call now only registers categories whose UID JEI does not
 * know yet, which today is none; the ones from the first call stay, so the recipes, catalysts and the categories
 * Garnished keeps for {@code registerRecipes} are unchanged. Should a later Garnished drop the inner call, the outer
 * one registers everything as before. {@link Pseudo} and {@code require = 0}: does nothing if Garnished is removed or
 * changed. Client-only (JEI plugins are never loaded on a dedicated server).
 */
@Pseudo
@Mixin(targets = "net.dakotapride.garnished.registry.JEI.GarnishedJEI")
public abstract class GarnishedJeiCategoriesMixin {
    @WrapOperation(
            method = "registerCategories(Lmezz/jei/api/registration/IRecipeCategoryRegistration;)V",
            at = @At(value = "INVOKE",
                    target = "Lmezz/jei/api/registration/IRecipeCategoryRegistration;addRecipeCategories([Lmezz/jei/api/recipe/category/IRecipeCategory;)V"),
            require = 0)
    private void oalgocraft$skipAlreadyRegistered(IRecipeCategoryRegistration registration, IRecipeCategory<?>[] categories,
                                                  Operation<Void> original) {
        IJeiHelpers helpers = registration.getJeiHelpers();
        List<IRecipeCategory<?>> missing = new ArrayList<>();
        for (IRecipeCategory<?> category : categories) {
            if (helpers.getRecipeType(category.getRecipeType().getUid()).isEmpty()) missing.add(category);
        }
        if (!missing.isEmpty()) original.call(registration, missing.toArray(new IRecipeCategory<?>[0]));
    }
}
