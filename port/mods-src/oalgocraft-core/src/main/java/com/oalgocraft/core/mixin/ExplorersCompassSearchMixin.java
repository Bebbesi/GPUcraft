package com.oalgocraft.core.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.oalgocraft.core.rules.StructureGate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;
import java.util.function.Function;

/**
 * Explorer's Compass 3.4.0 runs its own structure search (it never calls findNearestMapStructure). Every search, the
 * first one and "search for next", builds its workers in {@code SearchWorkerManager.createWorkers(level, player, stack,
 * structures, ...)}; structures above the player's Age are dropped there, and with none left the compass reports
 * "not found". {@link Pseudo} and {@code require = 0}: does nothing if Explorer's Compass is removed or changed.
 */
@Pseudo
@Mixin(targets = "com.chaosthedude.explorerscompass.worker.SearchWorkerManager")
public abstract class ExplorersCompassSearchMixin {
    @ModifyVariable(method = "createWorkers", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private List<Structure> oalgocraft$ageGate(List<Structure> structures,
                                               @Local(argsOnly = true) ServerLevel level,
                                               @Local(argsOnly = true) Player player) {
        return StructureGate.filterStructures(level, player, structures, Function.identity());
    }
}
