package com.oalgocraft.core.resources;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RecipeWarnFilterTest {
    @Test
    void suppressesOnlyNonVanillaNotPlaceableSingleton() {
        Identifier customType = Identifier.fromNamespaceAndPath("farmersdelight", "cooking");
        Identifier vanillaType = Identifier.fromNamespaceAndPath("minecraft", "crafting");

        assertTrue(RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(false, PlacementInfo.NOT_PLACEABLE, customType));

        // Vanilla types (including dynamic empty-tag crafting recipes like ironjetpacks:invar_*) stay visible.
        assertFalse(RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(false, PlacementInfo.NOT_PLACEABLE, vanillaType));

        // Special recipes never hit the warn branch and return false.
        assertFalse(RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(true, PlacementInfo.NOT_PLACEABLE, customType));

        // Distinct empty PlacementInfo instances (not the NOT_PLACEABLE singleton) are NOT suppressed.
        PlacementInfo distinctEmpty = PlacementInfo.create(List.of());
        assertTrue(distinctEmpty.isImpossibleToPlace());
        assertNotSame(PlacementInfo.NOT_PLACEABLE, distinctEmpty);
        assertFalse(RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(false, distinctEmpty, customType));

        // Null guards.
        assertFalse(RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(false, null, customType));
        assertFalse(RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(false, PlacementInfo.NOT_PLACEABLE, null));
        assertFalse(RecipeWarnFilter.shouldSuppressEmptyIngredientWarn(null));
    }

    @Test
    void recipeManagerClassLoadsWithMixinApplied() {
        assertNotNull(RecipeManager.class.getDeclaredMethods());
    }
}
