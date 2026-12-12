package com.oalgocraft.core.rules;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** {@link AgeRules} bound to the item registry, with a per-Item resolution cache (cleared on tag reload). */
public final class ItemAges {
    private static final AgeRules.Resolution AIR = new AgeRules.Resolution(0, AgeRules.Source.EXEMPT, "minecraft:air");

    private final AgeRules rules;
    private final Map<Item, AgeRules.Resolution> cache = new ConcurrentHashMap<>();

    public ItemAges(AgeRules rules) {
        this.rules = rules;
    }

    public AgeRules rules() {
        return rules;
    }

    public AgeRules.Resolution resolve(Item item) {
        if (item == null || item == Items.AIR) return AIR;
        AgeRules.Resolution r = cache.get(item);
        if (r == null) {
            r = compute(item);
            cache.put(item, r);
        }
        return r;
    }

    public int age(Item item) {
        return resolve(item).age();
    }

    public int age(ItemStack stack) {
        return stack.isEmpty() ? 0 : age(stack.getItem());
    }

    private AgeRules.Resolution compute(Item item) {
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        Collection<String> tags = rules.usesTags()
                ? item.builtInRegistryHolder().tags().map(t -> t.location().toString()).toList()
                : List.of();
        return rules.resolve(id, tags);
    }

    public void clearCache() {
        cache.clear();
    }
}
