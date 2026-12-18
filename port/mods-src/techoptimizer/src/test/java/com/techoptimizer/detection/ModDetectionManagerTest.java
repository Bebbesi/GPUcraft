package com.techoptimizer.detection;

import com.techoptimizer.api.TechMachineCategory;
import com.techoptimizer.api.TechModAdapter;
import java.util.Set;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModDetectionManagerTest {
    private interface FakeEnergyStorage {}

    private static final class CustomMachineEntity implements FakeEnergyStorage {}

    private static final class PlainSignEntity {}

    @Test
    void registersAllFourteenBuiltInTechModAdapters() {
        ModDetectionManager manager = new ModDetectionManager(simplePolicy(Set.of(), Set.of(), Set.of()));
        assertEquals(14, manager.getRegisteredAdapters().size());

        Set<String> expectedMods = Set.of(
            "create", "mekanism", "ae2", "refinedstorage", "thermal",
            "immersiveengineering", "industrialforegoing", "gtceu",
            "modern_industrialization", "powah", "enderio",
            "pneumaticcraft", "fluxnetworks", "rftoolsbase"
        );
        for (String modId : expectedMods) {
            assertTrue(manager.findAdapter(modId).isPresent(), "Missing adapter for " + modId);
        }
        // Alias lookup
        assertTrue(manager.findAdapter("rftoolsutility").isPresent());
        assertTrue(manager.findAdapter("thermal_expansion").isPresent());
        assertTrue(manager.findAdapter("gregtech").isPresent());
    }

    @Test
    void detectsKnownAdapterAndClassifiesCategory() {
        ModDetectionManager manager = new ModDetectionManager(simplePolicy(Set.of(), Set.of(), Set.of()));

        DetectionResult createBelt = manager.detectByMetadata("create:belt", "create", Object.class, true);
        assertTrue(createBelt.techMachine());
        assertEquals(TechMachineCategory.ITEM_CONDUIT, createBelt.category());
        assertEquals("create", createBelt.adapterId());

        DetectionResult mekTurbine = manager.detectByMetadata("mekanismgenerators:turbine_casing", "mekanismgenerators", Object.class, false);
        assertTrue(mekTurbine.techMachine());
        assertEquals(TechMachineCategory.MULTIBLOCK, mekTurbine.category());
        assertEquals("mekanism", mekTurbine.adapterId());
    }

    @Test
    void fallbackDetectsViaNamespaceHierarchyAndCustomRenderer() {
        ModDetectionManager manager = new ModDetectionManager(simplePolicy(Set.of(), Set.of(), Set.of()));

        DetectionResult modHeuristic = manager.detectByMetadata("supertech:ore_washer", "supertech", Object.class, false);
        assertTrue(modHeuristic.techMachine());
        assertEquals("fallback", modHeuristic.adapterId());

        DetectionResult hierarchyMatch = manager.detectByMetadata("somemod:widget", "somemod", CustomMachineEntity.class, false);
        assertTrue(hierarchyMatch.techMachine());
        assertEquals("class_hierarchy", hierarchyMatch.reason());

        DetectionResult customBerKeyword = manager.detectByMetadata("somemod:kinetic_pump", "somemod", PlainSignEntity.class, true);
        assertTrue(customBerKeyword.techMachine());
        assertEquals(TechMachineCategory.FLUID_PIPE, customBerKeyword.category());

        DetectionResult vanillaSign = manager.detectByMetadata("minecraft:sign", "minecraft", PlainSignEntity.class, true);
        assertFalse(vanillaSign.techMachine());
        assertFalse(vanillaSign.shouldTrack());
    }

    @Test
    void respectsWhitelistBlacklistAndExcludedMods() {
        ModDetectionManager manager = new ModDetectionManager(simplePolicy(
            Set.of("minecraft:beacon"),
            Set.of("create:cogwheel"),
            Set.of("mekanism")
        ));

        DetectionResult whitelisted = manager.detectByMetadata("minecraft:beacon", "minecraft", PlainSignEntity.class, true);
        assertTrue(whitelisted.whitelisted());
        assertTrue(whitelisted.shouldTrack());

        DetectionResult blacklisted = manager.detectByMetadata("create:cogwheel", "create", Object.class, true);
        assertTrue(blacklisted.blacklisted());
        assertTrue(blacklisted.shouldTrack());

        DetectionResult excluded = manager.detectByMetadata("mekanism:enrichment_chamber", "mekanism", Object.class, true);
        assertTrue(excluded.modExcluded());
        assertFalse(excluded.shouldTrack());
    }

    @Test
    void clearCacheResetsCachedTypeCount() {
        ModDetectionManager manager = new ModDetectionManager(simplePolicy(Set.of(), Set.of(), Set.of()));
        assertEquals(0, manager.getCachedTypeCount());
        manager.clearCache();
        assertEquals(0, manager.getCachedTypeCount());
    }

    @Test
    void findAdapterCachesLookupsAndInvalidatesOnRegister() {
        ModDetectionManager manager = new ModDetectionManager(simplePolicy(Set.of(), Set.of(), Set.of()));
        assertTrue(manager.findAdapter("customtech").isEmpty());
        assertTrue(manager.findAdapter("CUSTOMTECH").isEmpty());

        TechModAdapter adapter = new TechModAdapter() {
            @Override
            public String getModId() {
                return "customtech";
            }

            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public TechMachineCategory classify(net.minecraft.world.level.block.entity.BlockEntity be) {
                return TechMachineCategory.PROCESSING_MACHINE;
            }
        };
        manager.registerAdapter(adapter);
        assertEquals("customtech", manager.findAdapter("CUSTOMTECH").orElseThrow().getModId());
        assertEquals("create", manager.findAdapter("CREATE").orElseThrow().getModId());
        manager.clearCache();
        assertEquals("customtech", manager.findAdapter("customtech").orElseThrow().getModId());
    }

    private static DetectionPolicy simplePolicy(Set<String> whitelist, Set<String> blacklist, Set<String> excludedMods) {
        return new DetectionPolicy() {
            @Override
            public boolean isWhitelisted(String blockEntityId) {
                return whitelist.contains(blockEntityId);
            }

            @Override
            public boolean isBlacklisted(String blockEntityId) {
                return blacklist.contains(blockEntityId);
            }

            @Override
            public boolean isModExcluded(String modId) {
                return excludedMods.contains(modId);
            }

            @Override
            public boolean hasCustomRenderer(BlockEntityType<?> type) {
                return false;
            }
        };
    }
}
