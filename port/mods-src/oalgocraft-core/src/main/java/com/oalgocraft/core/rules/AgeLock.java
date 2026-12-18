package com.oalgocraft.core.rules;

import com.oalgocraft.core.progression.AgeState;
import com.oalgocraft.core.sync.ClientState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Shared lock predicate used by server events and client presentation. */
public final class AgeLock {
    public static final Component HIDDEN_NAME = Component.literal("???");

    private AgeLock() {
    }

    public static int requiredAge(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        boolean clientSide = player.level().isClientSide();
        ItemAges ages = RulesManager.forSide(clientSide);
        AgeRules rules = ages.rules();
        if (player.isCreative() && rules.exemptCreative()) return 0;
        return ages.age(stack);
    }

    public static int playerAge(Player player) {
        if (player.level().isClientSide()) return ClientState.age();
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            return AgeState.getAge(serverPlayer);
        }
        return AgeState.MIN_AGE;
    }

    public static boolean isLocked(Player player, ItemStack stack) {
        int required = requiredAge(player, stack);
        return required > playerAge(player);
    }

    public static boolean isLocked(Player player, ItemStack stack, int age) {
        return requiredAge(player, stack) > age;
    }
}
