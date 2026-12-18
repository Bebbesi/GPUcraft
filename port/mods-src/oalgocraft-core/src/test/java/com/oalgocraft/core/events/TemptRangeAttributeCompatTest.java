package com.oalgocraft.core.events;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TemptRangeAttributeCompatTest {
    @Test
    void modBusListenerPopulatesDefaultAttributesAndSkipsPlayerAndArmorStand() {
        assertFalse(Attributes.TEMPT_RANGE.value().isClientSyncable());
        assertEquals(10.0, Attributes.TEMPT_RANGE.value().getDefaultValue());

        // Verified against the live NeoForge unitTest mod-bus run (OalgoCraft registers at LOWEST).
        AttributeSupplier villager = DefaultAttributes.getSupplier(EntityTypes.VILLAGER);
        assertTrue(villager.hasAttribute(Attributes.TEMPT_RANGE));
        assertEquals(10.0, villager.getBaseValue(Attributes.TEMPT_RANGE));

        AttributeSupplier zombie = DefaultAttributes.getSupplier(EntityTypes.ZOMBIE);
        assertTrue(zombie.hasAttribute(Attributes.TEMPT_RANGE));
        assertEquals(10.0, zombie.getBaseValue(Attributes.TEMPT_RANGE));

        AttributeSupplier cow = DefaultAttributes.getSupplier(EntityTypes.COW);
        assertTrue(cow.hasAttribute(Attributes.TEMPT_RANGE));

        assertFalse(DefaultAttributes.getSupplier(EntityTypes.PLAYER).hasAttribute(Attributes.TEMPT_RANGE));
        assertFalse(DefaultAttributes.getSupplier(EntityTypes.ARMOR_STAND).hasAttribute(Attributes.TEMPT_RANGE));
    }

    @Test
    void addsMissingTemptRangePreservesPreExistingAndSkipsPlayerAndArmorStand() {
        Map<EntityType<? extends LivingEntity>, AttributeSupplier.Builder> modifications = new HashMap<>();
        AttributeSupplier.Builder customZombie = new AttributeSupplier.Builder().add(Attributes.TEMPT_RANGE, 24.0);
        modifications.put(EntityTypes.ZOMBIE, customZombie);

        // Simulate a fresh pre-modification snapshot where only COW and ZOMBIE have TEMPT_RANGE.
        Set<EntityType<? extends LivingEntity>> vanillaHas = Set.of(EntityTypes.COW);
        List<EntityType<? extends LivingEntity>> types = List.of(
                EntityTypes.VILLAGER,
                EntityTypes.ZOMBIE,
                EntityTypes.COW,
                EntityTypes.PLAYER,
                EntityTypes.ARMOR_STAND
        );
        EntityAttributeModificationEvent event = new EntityAttributeModificationEvent(modifications) {
            @Override
            public List<EntityType<? extends LivingEntity>> getTypes() {
                return types;
            }

            @Override
            public boolean has(EntityType<? extends LivingEntity> entityType, Holder<Attribute> attribute) {
                AttributeSupplier.Builder pending = modifications.get(entityType);
                return (attribute == Attributes.TEMPT_RANGE && vanillaHas.contains(entityType))
                        || (pending != null && pending.hasAttribute(attribute));
            }
        };

        assertFalse(event.has(EntityTypes.VILLAGER, Attributes.TEMPT_RANGE));
        assertTrue(event.has(EntityTypes.ZOMBIE, Attributes.TEMPT_RANGE));
        assertTrue(event.has(EntityTypes.COW, Attributes.TEMPT_RANGE));

        TemptRangeAttributeCompat.onModifyEntityAttributes(event);
        assertEquals(2, modifications.size());

        // Second pass is strictly idempotent (checked before build() freezes builders).
        TemptRangeAttributeCompat.onModifyEntityAttributes(event);
        assertEquals(2, modifications.size());

        AttributeSupplier.Builder villagerBuilder = modifications.get(EntityTypes.VILLAGER);
        assertNotNull(villagerBuilder);
        assertEquals(10.0, villagerBuilder.build().getBaseValue(Attributes.TEMPT_RANGE));

        assertSame(customZombie, modifications.get(EntityTypes.ZOMBIE));
        assertEquals(24.0, customZombie.build().getBaseValue(Attributes.TEMPT_RANGE));

        assertFalse(modifications.containsKey(EntityTypes.COW));
        assertFalse(modifications.containsKey(EntityTypes.PLAYER));
        assertFalse(modifications.containsKey(EntityTypes.ARMOR_STAND));
    }
}
