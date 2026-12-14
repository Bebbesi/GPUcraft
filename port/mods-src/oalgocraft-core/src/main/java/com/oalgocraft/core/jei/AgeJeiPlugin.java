package com.oalgocraft.core.jei;

import com.oalgocraft.core.OalgoCraft;
import com.oalgocraft.core.rules.AgeLock;
import com.oalgocraft.core.sync.ClientState;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Hides future-Age items from JEI and restores them as the server advances the player's Age. */
@JeiPlugin
public final class AgeJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(OalgoCraft.MOD_ID, "age_lock");
    private static final AtomicBoolean LISTENER_REGISTERED = new AtomicBoolean(false);
    private static volatile IJeiRuntime runtime;
    // JEI's getAllItemStacks() omits stacks removed at runtime, so we cache them to restore when Age advances.
    private static Map<Item, List<ItemStack>> hiddenStacks = new HashMap<>();

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        hiddenStacks.clear();
        if (LISTENER_REGISTERED.compareAndSet(false, true)) {
            ClientState.addListener(AgeJeiPlugin::refreshVisibility);
        }
        refreshVisibility();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        hiddenStacks.clear();
    }

    public static void refreshVisibility() {
        Minecraft.getInstance().execute(AgeJeiPlugin::applyVisibility);
    }

    private static void applyVisibility() {
        IJeiRuntime currentRuntime = runtime;
        if (currentRuntime == null) return;

        Player player = Minecraft.getInstance().player;
        var manager = currentRuntime.getIngredientManager();
        Collection<ItemStack> current = manager.getAllItemStacks();

        List<ItemStack> hide = new ArrayList<>();
        List<ItemStack> show = new ArrayList<>();

        // 1. Check currently visible stacks and hide any newly locked items (caching them for later restore).
        for (ItemStack stack : current) {
            if (stack.isEmpty()) continue;
            if (player != null && AgeLock.isLocked(player, stack)) {
                hiddenStacks.computeIfAbsent(stack.getItem(), k -> new ArrayList<>()).add(stack);
                hide.add(stack);
            }
        }

        // 2. Check cached hidden stacks and restore any that are now unlocked.
        Set<Item> toRestore = new HashSet<>();
        for (Map.Entry<Item, List<ItemStack>> entry : hiddenStacks.entrySet()) {
            List<ItemStack> stacks = entry.getValue();
            if (!stacks.isEmpty() && (player == null || !AgeLock.isLocked(player, stacks.getFirst()))) {
                show.addAll(stacks);
                toRestore.add(entry.getKey());
            }
        }
        toRestore.forEach(hiddenStacks::remove);

        if (!show.isEmpty()) manager.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, show);
        if (!hide.isEmpty()) manager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hide);
    }
}
