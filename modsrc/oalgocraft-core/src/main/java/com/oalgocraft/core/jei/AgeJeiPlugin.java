package com.oalgocraft.core.jei;

import com.oalgocraft.core.OalgoCraft;
import com.oalgocraft.core.rules.AgeLock;
import com.oalgocraft.core.sync.ClientState;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Hides future-Age items from JEI and restores them as the server advances the player's Age. */
@JeiPlugin
public final class AgeJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(OalgoCraft.MOD_ID, "age_lock");
    private static final AtomicBoolean LISTENER_REGISTERED = new AtomicBoolean(false);
    private static volatile IJeiRuntime runtime;
    private static Set<Item> hiddenItems = Set.of();

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        if (LISTENER_REGISTERED.compareAndSet(false, true)) {
            ClientState.addListener(AgeJeiPlugin::refreshVisibility);
        }
        refreshVisibility();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        hiddenItems = Set.of();
    }

    public static void refreshVisibility() {
        Minecraft.getInstance().execute(AgeJeiPlugin::applyVisibility);
    }

    private static void applyVisibility() {
        IJeiRuntime currentRuntime = runtime;
        if (currentRuntime == null) return;

        // ItemStack has no value equality, so visibility is tracked per Item (the lock is per Item anyway).
        Player player = Minecraft.getInstance().player;
        Collection<ItemStack> current = currentRuntime.getIngredientManager().getAllItemStacks();
        Set<Item> nextHidden = new HashSet<>();
        List<ItemStack> hide = new ArrayList<>();
        List<ItemStack> show = new ArrayList<>();
        for (ItemStack stack : current) {
            if (stack.isEmpty()) continue;
            boolean locked = player != null && AgeLock.isLocked(player, stack);
            boolean wasHidden = hiddenItems.contains(stack.getItem());
            if (locked) {
                nextHidden.add(stack.getItem());
                if (!wasHidden) hide.add(stack);
            } else if (wasHidden) {
                show.add(stack);
            }
        }
        var visibility = currentRuntime.getIngredientVisibility();
        if (!show.isEmpty()) visibility.unhideIngredients(VanillaTypes.ITEM_STACK, show, EnumSet.allOf(UidContext.class));
        if (!hide.isEmpty()) visibility.hideIngredients(VanillaTypes.ITEM_STACK, hide, EnumSet.allOf(UidContext.class));
        hiddenItems = Set.copyOf(nextHidden);
    }
}
