package com.oalgocraft.core.events;

import com.oalgocraft.core.OalgoCraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;

/**
 * Ensures non-{@code Animal} living entities carry MC 26.4's {@link Attributes#TEMPT_RANGE}
 * attribute (default {@code 10.0}, range {@code 0.0..2048.0}, not client-synced).
 *
 * <p>In MC 26.4, {@code minecraft:tempt_range} is only registered on {@code Animal} (plus
 * {@code HappyGhast} and {@code SulfurCube}), not on {@code Mob}. Mods such as Quark
 * ({@code VillagersFollowEmeraldsModule}) and custom {@code TemptGoal} / {@code TemptingSensor}
 * callers attach tempt AI to entities like {@link EntityTypes#VILLAGER} and call
 * {@code getAttributeValue(Attributes.TEMPT_RANGE)}, throwing {@link IllegalArgumentException}
 * when the attribute is absent.
 *
 * <p>Registered at {@code EventPriority.LOWEST} on the mod event bus so any mod-supplied custom
 * {@code TEMPT_RANGE} value is registered first and preserved untouched. {@link EntityTypes#PLAYER}
 * and {@link EntityTypes#ARMOR_STAND} are skipped.
 */
public final class TemptRangeAttributeCompat {
    private TemptRangeAttributeCompat() {
    }

    public static void onModifyEntityAttributes(EntityAttributeModificationEvent event) {
        int added = 0;
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            if (type == EntityTypes.PLAYER || type == EntityTypes.ARMOR_STAND) {
                continue;
            }
            if (!event.has(type, Attributes.TEMPT_RANGE)) {
                event.add(type, Attributes.TEMPT_RANGE);
                added++;
            }
        }
        if (added > 0) {
            OalgoCraft.LOG.info("[oalgocraft] Added default minecraft:tempt_range attribute to {} entity type(s)", added);
        }
    }
}
