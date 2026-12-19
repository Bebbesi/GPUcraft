package com.oalgocraft.core.progression;

import com.oalgocraft.core.rules.AgeRules;
import com.oalgocraft.core.rules.ItemAges;
import com.oalgocraft.core.rules.RulesManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Deferred one-time delivery of mod guide books whose first-join auto-grant is disabled in pack configs so they do not
 * get ejected as locked items at Age 1 spawn. Each item's required Age is resolved dynamically against
 * {@code config/oalgocraft/ages.json} whenever a player's Age unlocks or advances.
 */
public final class StarterBookGrants {
    static final String GRANTED_BOOKS_TAG = "oalgocraft_granted_books";

    static final List<String> DEFERRED_BOOKS = List.of(
            "alexsmobs:animal_dictionary",
            "ars_nouveau:worn_notebook",
            "tconstruct:materials_and_you",
            "mts:mts.handbook_car",
            "mts:mts.handbook_plane",
            "mts:mts.partscanner"
    );

    private StarterBookGrants() {
    }

    /**
     * Grants every deferred starter book whose resolved Age is now {@code <= playerAge} and which has not already been
     * granted to this player. Missing/uninstalled mod items are skipped without recording a grant flag.
     */
    public static int grantUnlockedBooks(ServerPlayer player, int playerAge) {
        if (player == null || playerAge < AgeState.MIN_AGE) return 0;
        ItemAges ages = RulesManager.server();
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        CompoundTag granted = persisted.getCompoundOrEmpty(GRANTED_BOOKS_TAG);

        int count = 0;
        for (String itemId : DEFERRED_BOOKS) {
            if (granted.getBooleanOr(itemId, false)) continue;
            Identifier id = Identifier.tryParse(itemId);
            if (id == null) continue;
            Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item == null || item == Items.AIR) continue;
            ItemStack stack = new ItemStack(item);
            if (ages.age(stack) > playerAge) continue;

            granted.putBoolean(itemId, true);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false, Prediction.SERVER_ONLY);
            }
            count++;
        }

        if (count > 0) {
            persisted.put(GRANTED_BOOKS_TAG, granted);
            root.put(Player.PERSISTED_NBT_TAG, persisted);
        }
        return count;
    }

    /**
     * Defensive backup on {@code PlayerEvent.Clone} so the granted-books map always survives death and End returns even
     * if another handler replaces {@code PlayerPersisted}.
     */
    public static void copyOnClone(Player original, Player clone) {
        if (original == null || clone == null) return;
        CompoundTag origPersisted = original.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        CompoundTag origGranted = origPersisted.getCompoundOrEmpty(GRANTED_BOOKS_TAG);
        if (origGranted.isEmpty()) return;

        CompoundTag cloneRoot = clone.getPersistentData();
        CompoundTag clonePersisted = cloneRoot.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        if (!clonePersisted.contains(GRANTED_BOOKS_TAG)) {
            clonePersisted.put(GRANTED_BOOKS_TAG, origGranted.copy());
            cloneRoot.put(Player.PERSISTED_NBT_TAG, clonePersisted);
        }
    }

    /** Pure, Minecraft-free selector mirroring {@link #grantUnlockedBooks} for unit tests. */
    static List<String> selectBooksToGrant(
            AgeRules rules,
            int playerAge,
            Set<String> alreadyGranted,
            Predicate<String> itemExists
    ) {
        if (rules == null || playerAge < AgeState.MIN_AGE) return List.of();
        List<String> newlyGranted = new ArrayList<>();
        for (String itemId : DEFERRED_BOOKS) {
            if (alreadyGranted.contains(itemId)) continue;
            if (!itemExists.test(itemId)) continue;
            int requiredAge = rules.resolve(itemId, List.of()).age();
            if (requiredAge <= playerAge) {
                alreadyGranted.add(itemId);
                newlyGranted.add(itemId);
            }
        }
        return newlyGranted;
    }
}
