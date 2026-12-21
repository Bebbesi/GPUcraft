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
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Tags {@code worldgen-worker} threads executing terrain/biome generation for Mode 2 passive chunks
 * so {@code HybridUnisonDispatcher} routes them through the GPU-preferred & micro-batched path.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
    @Inject(
            method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;",
            at = @At("HEAD")
    )
    private void gpucraft$enterPassiveWorker(
            ChunkAccess chunk,
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            WorldGenRegion region,
            Set<Holder<Biome>> possibleBiomes,
            NoiseSettings noiseSettings,
            CallbackInfoReturnable<ChunkAccess> cir
    ) {
        PassiveChunkContext.enterPassiveWorker(chunk != null && PassiveChunkContext.isPassiveChunk(chunk.getPos()));
    }

    @Inject(
            method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;",
            at = @At("RETURN")
    )
    private void gpucraft$exitPassiveWorker(
            ChunkAccess chunk,
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            WorldGenRegion region,
            Set<Holder<Biome>> possibleBiomes,
            NoiseSettings noiseSettings,
            CallbackInfoReturnable<ChunkAccess> cir
    ) {
        PassiveChunkContext.exitPassiveWorker(false);
    }
}
