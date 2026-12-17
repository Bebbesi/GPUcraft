package com.oalgocraft.core.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Accessories keeps its own equipment slots (Aether gloves, pendants and capes, Artifacts, the backpack slot), separate
 * from Curios and from the player inventory, so the Age lock has to scan them too.
 *
 * <p>MC 26.4 PORT GUARD: Accessories does not yet have a NeoForge 26.4 release/API jar. This method is temporarily
 * stubbed to return {@code false} until Accessories 26.4 is available.
 */
public final class AccessoriesCompat {
    private AccessoriesCompat() {}

    /** Removes every stack matching {@code locked} from the player's accessory and cosmetic slots; returns true if any was removed. */
    public static boolean eject(ServerPlayer player, Predicate<ItemStack> locked, Consumer<ItemStack> drop) {
        return false;
    }
}
