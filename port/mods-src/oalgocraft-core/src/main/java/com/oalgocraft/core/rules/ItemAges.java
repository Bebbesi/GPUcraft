package com.oalgocraft.core.rules;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * {@link AgeRules} bound to the item registry, with two caches cleared on tag reload: the full resolution per Item
 * (for commands and tooltips) and a flat byte array indexed by the item's registry id for {@link #age(Item)}, which
 * runs for every inventory slot of every player and must not hash or allocate.
 */
public final class ItemAges {
    private static final AgeRules.Resolution AIR = new AgeRules.Resolution(0, AgeRules.Source.EXEMPT, "minecraft:air");
    private static final byte UNKNOWN = -1;

    private final AgeRules rules;
    private final Map<Item, AgeRules.Resolution> cache = new ConcurrentHashMap<>();
    /** age + 0, or UNKNOWN; byte writes are atomic, so a race only computes the same value twice. */
    private volatile byte[] ageById = new byte[0];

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
        if (item == null || item == Items.AIR) return 0;
        int id = BuiltInRegistries.ITEM.getId(item);
        byte[] table = ageById;
        if (id < 0) return resolve(item).age();
        if (id >= table.length) {
            synchronized (this) {
                table = ageById;
                if (id >= table.length) {
                    byte[] grown = new byte[Math.max(id + 1, BuiltInRegistries.ITEM.size())];
                    java.util.Arrays.fill(grown, UNKNOWN);
                    System.arraycopy(table, 0, grown, 0, table.length);
                    ageById = table = grown;
                }
            }
        }
        byte cached = table[id];
        if (cached != UNKNOWN) return cached;
        int age = resolve(item).age();
        table[id] = (byte) age;
        return age;
    }

    public int age(ItemStack stack) {
        return stack.isEmpty() ? 0 : age(stack.getItem());
    }

    private AgeRules.Resolution compute(Item item) {
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        if (!rules.usesTags()) {
            return rules.resolve(id, List.of());
        }
        return rules.resolve(id, () -> item.builtInRegistryHolder().tags()
                .map(t -> t.location().toString())
                .collect(Collectors.toCollection(HashSet::new)));
    }

    public void clearCache() {
        cache.clear();
        ageById = new byte[0];
    }
}
