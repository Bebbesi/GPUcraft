package com.oalgocraft.core.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The Undergarden 0.9.6: the JEI infuser category declares {@code RecipeType<InfusingRecipe> RECIPE_TYPE} but builds it
 * with {@code RecipeType.create("undergarden", "infusing", InfuserConversionRecipe.class)}. {@code InfusingRecipe} is
 * an interface with two record implementations, {@code InfuserConversionRecipe} and {@code ItemInfusingRecipe}, and
 * {@code UGJEIPlugin.registerRecipes} passes every recipe of the {@code undergarden:infusing} recipe type (unwrapped
 * with {@code RecipeHolder::value}) to {@code addRecipes}. The mod ships both kinds (e.g. {@code armor_infusing.json}),
 * so JEI's {@code ErrorUtil.validateRecipes} rejects the whole list ("recipes must be an instance of ...
 * InfuserConversionRecipe"), logs "Caught an error from mod plugin ... undergarden:jei" and the Infusing category stays
 * empty, i.e. hidden. The category itself only ever uses {@code InfusingRecipe} ({@code setRecipe}, {@code draw}), so
 * the recipe class of the type is widened to that interface (found among the interfaces of the class passed in; left
 * as is if it is not there). All users of the type (category, recipes, catalyst) share this one static field.
 * {@link Pseudo} and {@code require = 0}: does nothing if The Undergarden is removed or changed. Client-only.
 */
@Pseudo
@Mixin(targets = "quek.undergarden.compat.jei.category.InfusingJEIRecipeCategory")
public abstract class UndergardenInfusingRecipeTypeMixin {
    @ModifyArg(
            method = "<clinit>",
            at = @At(value = "INVOKE",
                    target = "Lmezz/jei/api/recipe/RecipeType;create(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Class;)Lmezz/jei/api/recipe/RecipeType;"),
            index = 2,
            require = 0)
    private static Class<?> oalgocraft$widenRecipeClass(Class<?> recipeClass) {
        if (recipeClass == null) return null;
        for (Class<?> itf : recipeClass.getInterfaces()) {
            if ("quek.undergarden.recipe.InfusingRecipe".equals(itf.getName())) return itf;
        }
        return recipeClass;
    }
}
