package com.oalgocraft.core.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.oalgocraft.core.rules.StructureGate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Structure Age gate for every vanilla-style structure search: {@code /locate structure}, eyes of ender, explorer and
 * treasure maps from loot and cartographers, dolphins and the boss mods' locator items all end in
 * {@link ChunkGenerator#findNearestMapStructure}. Structures above the Age of the player nearest to the search origin
 * are removed from the set searched for; with none left the search finds nothing ("Could not find", a blank map, an
 * eye that does not fly). Searches with no player nearby (the server console) are not filtered.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorLocateMixin {
    @ModifyVariable(method = "findNearestMapStructure", at = @At("HEAD"), argsOnly = true)
    private HolderSet<Structure> oalgocraft$ageGate(HolderSet<Structure> structures,
                                                    @Local(argsOnly = true) ServerLevel level,
                                                    @Local(argsOnly = true) BlockPos origin) {
        if (!StructureGate.rules().blockLocate()) return structures;
        int age = StructureGate.locatorAge(level, origin);
        return age < 0 ? structures : StructureGate.filter(level.registryAccess(), structures, age);
    }
}
