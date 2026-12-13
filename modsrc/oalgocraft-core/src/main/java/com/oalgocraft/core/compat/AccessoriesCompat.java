package com.oalgocraft.core.compat;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Accessories keeps its own equipment slots (Aether gloves, pendants and capes, Artifacts, the backpack slot), separate
 * from Curios and from the player inventory, so the Age lock has to scan them too. Only loaded when Accessories is
 * installed: the caller checks {@code ModList.isLoaded("accessories")} first, since this class links against its API.
 */
public final class AccessoriesCompat {
    private AccessoriesCompat() {}

    /** Removes every stack matching {@code locked} from the player's accessory and cosmetic slots; returns true if any was removed. */
    public static boolean eject(ServerPlayer player, Predicate<ItemStack> locked, Consumer<ItemStack> drop) {
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) return false;
        boolean found = false;
        for (AccessoriesContainer container : capability.getContainers().values()) {
            // Clearing the slot is enough: Accessories compares each slot with its previous content every tick and
            // runs the unequip hooks (attribute modifiers, sounds) itself.
            boolean changed = clear(container.getAccessories(), locked, drop)
                    | clear(container.getCosmeticAccessories(), locked, drop);
            if (changed) {
                container.markChanged();
                found = true;
            }
        }
        return found;
    }

    private static boolean clear(Container slots, Predicate<ItemStack> locked, Consumer<ItemStack> drop) {
        if (slots == null) return false;
        boolean changed = false;
        for (int i = 0; i < slots.getContainerSize(); i++) {
            ItemStack stack = slots.getItem(i);
            if (stack.isEmpty() || !locked.test(stack)) continue;
            ItemStack preserved = stack.copy();
            slots.setItem(i, ItemStack.EMPTY);
            drop.accept(preserved);
            changed = true;
        }
        return changed;
    }
}
