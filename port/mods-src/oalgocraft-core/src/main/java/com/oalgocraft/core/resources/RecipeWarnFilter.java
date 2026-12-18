package com.oalgocraft.core.resources;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Decides whether {@code RecipeManager}'s "can't be placed due to empty ingredients" warning
 * should be downgraded to {@code DEBUG} for a recipe.
 *
 * <p>Only suppresses the warning when {@code !recipe.isSpecial()},
 * {@code recipe.placementInfo() == PlacementInfo.NOT_PLACEABLE} (exact singleton identity),
 * and the recipe's {@link RecipeType} is outside the {@code minecraft} namespace.
 * Vanilla recipe types (including dynamic shaped crafting recipes with empty tags such as
 * {@code ironjetpacks:invar_*}) and distinct empty {@link PlacementInfo} instances continue
 * to log at {@code WARN}.
 */
public final class RecipeWarnFilter {
    private RecipeWarnFilter() {
    }

    public static boolean shouldSuppressEmptyIngredientWarn(Recipe<?> recipe) {
        if (recipe == null || recipe.isSpecial()) {
            return false;
        }
        if (recipe.placementInfo() != PlacementInfo.NOT_PLACEABLE) {
            return false;
        }
        RecipeType<?> type = recipe.getType();
        if (type == null) {
            return false;
        }
        Identifier typeId = BuiltInRegistries.RECIPE_TYPE.getKey(type);
        return shouldSuppressEmptyIngredientWarn(false, PlacementInfo.NOT_PLACEABLE, typeId);
    }

    static boolean shouldSuppressEmptyIngredientWarn(
            boolean special,
            PlacementInfo placementInfo,
            Identifier recipeTypeId
    ) {
        if (special || placementInfo != PlacementInfo.NOT_PLACEABLE || recipeTypeId == null) {
            return false;
        }
        return !"minecraft".equals(recipeTypeId.getNamespace());
    }
}
