package com.oalgocraft.gpucraft.mixin;

import com.oalgocraft.gpucraft.passive.PassiveChunkContext;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Set;

/**
 * Wraps {@code NoiseBasedChunkGenerator#buildTerrain} in an exception-safe {@code try/finally}
 * on {@code worldgen-worker} threads so Mode 2 passive chunks use GPU-preferred routing and
 * worker thread state is always restored even if a broken modded chunk throws.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
    @Shadow
    private ChunkAccess buildTerrain(
            ChunkAccess chunk,
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            WorldGenRegion region,
            Set<Holder<Biome>> possibleBiomes,
            NoiseSettings noiseSettings
    ) {
        throw new AssertionError();
    }

    @Redirect(
            method = "lambda$buildTerrain$0",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/NoiseBasedChunkGenerator;buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;"
            )
    )
    private ChunkAccess gpucraft$wrapBuildTerrain(
            NoiseBasedChunkGenerator instance,
            ChunkAccess chunk,
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            WorldGenRegion region,
            Set<Holder<Biome>> possibleBiomes,
            NoiseSettings noiseSettings
    ) {
        boolean prev = PassiveChunkContext.enterPassiveWorker(
                chunk != null && PassiveChunkContext.isPassiveChunk(chunk.getPos()));
        try {
            return this.buildTerrain(chunk, blender, randomState, structureManager, region, possibleBiomes, noiseSettings);
        } finally {
            PassiveChunkContext.exitPassiveWorker(prev);
        }
    }
}
