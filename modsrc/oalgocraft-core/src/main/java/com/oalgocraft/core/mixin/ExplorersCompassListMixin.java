package com.oalgocraft.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.oalgocraft.core.rules.StructureGate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Explorer's Compass 3.4.0: right-clicking the compass sends the player the list of structures it can search for
 * ({@code StructureUtils.getAllowedStructureKeys}, inside {@code ExplorersCompassItem.use}). Structures above the
 * player's Age are left out, so the compass screen only lists what the player may look for. The search itself is
 * gated separately (ExplorersCompassSearchMixin). {@link Pseudo} and {@code require = 0}.
 */
@Pseudo
@Mixin(targets = "com.chaosthedude.explorerscompass.items.ExplorersCompassItem")
public abstract class ExplorersCompassListMixin {
    @WrapOperation(method = "use",
            at = @At(value = "INVOKE",
                    target = "Lcom/chaosthedude/explorerscompass/util/StructureUtils;getAllowedStructureKeys(Lnet/minecraft/server/level/ServerLevel;)Ljava/util/List;"),
            require = 0)
    private List<ResourceLocation> oalgocraft$ageGate(ServerLevel level, Operation<List<ResourceLocation>> original,
                                                      @Local(argsOnly = true) Player player) {
        List<ResourceLocation> keys = original.call(level);
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return StructureGate.filterStructures(level, player, keys, registry::get);
    }
}
