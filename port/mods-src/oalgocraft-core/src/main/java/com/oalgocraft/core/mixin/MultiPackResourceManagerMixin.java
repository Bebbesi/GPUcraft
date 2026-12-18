package com.oalgocraft.core.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.oalgocraft.core.resources.FallbackItemDefinitionPack;
import com.oalgocraft.core.resources.LegacyDataMapBridge;
import com.oalgocraft.core.resources.OalgoWorldgenPackFilter;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/**
 * Filters legacy 1.21.1 {@code oalgocraft} worldgen/dimension entries out of KubeJS's file resource pack
 * so {@code oalgocraft-core}'s MC 26.4 schemas always win even if {@code kubejs/data/oalgocraft} is unmigrated.
 */
@Mixin(MultiPackResourceManager.class)
public abstract class MultiPackResourceManagerMixin {
    @ModifyVariable(
            method = "<init>(Lnet/minecraft/server/packs/PackType;Ljava/util/List;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private static List<PackResources> oalgocraft$filterLegacyKubeJsWorldgen(
            List<PackResources> packs,
            @Local(argsOnly = true) PackType type) {
        List<PackResources> filtered = OalgoWorldgenPackFilter.filterKubeJsPacks(type, packs);
        if (type == PackType.CLIENT_RESOURCES) {
            return FallbackItemDefinitionPack.prependIfNeeded(filtered);
        }
        if (type == PackType.SERVER_DATA) {
            return LegacyDataMapBridge.prepareServerDataPacks(filtered);
        }
        return filtered;
    }
}
