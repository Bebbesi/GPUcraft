package com.oalgocraft.gpucraft.mixin;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.gpu.BiomeCompatBridge;
import com.oalgocraft.gpucraft.gpu.DensityBufferAccess;
import com.oalgocraft.gpucraft.gpu.HybridUnisonDispatcher;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin {
    @Shadow
    private Climate.ParameterList<Holder<Biome>> parameters() {
        throw new AssertionError();
    }

    @Shadow
    public abstract Holder<Biome> getNoiseBiome(Climate.TargetPoint targetPoint);

    @Inject(method = "createResolverForChunk", at = @At("HEAD"), cancellable = true)
    private void gpucraft$tryGpuBiomeResolver(
            Climate.Sampler sampler,
            int minQuartX, int minQuartY, int minQuartZ,
            int sizeX, int sizeY, int sizeZ,
            CallbackInfoReturnable<NoiseBiomeResolver> cir
    ) {
        HybridUnisonDispatcher disp = GpuCraft.TERRAIN_ENGINE.dispatcher();
        if (!disp.isGpuBiomesActiveForCurrentMode()) {
            return;
        }
        Climate.ParameterList<Holder<Biome>> params = this.parameters();
        BiomeCompatBridge.TreeSelection selection = BiomeCompatBridge.resolveTreeForChunk(
                params, minQuartX, minQuartZ, sizeX, sizeZ);
        if (selection == null) {
            return;
        }

        DensityVolume volume = new DensityVolume(
                sizeX, sizeY, sizeZ,
                QuartPos.toBlock(minQuartX), QuartPos.toBlock(minQuartY), QuartPos.toBlock(minQuartZ),
                4, 4, 4
        );
        int count = volume.size();
        if (count < 64) {
            return;
        }

        DensityBuffer tempBuf = DensityBuffer.createUnpooled(count);
        DensityBuffer humBuf = DensityBuffer.createUnpooled(count);
        DensityBuffer contBuf = DensityBuffer.createUnpooled(count);
        DensityBuffer erosBuf = DensityBuffer.createUnpooled(count);
        DensityBuffer depthBuf = DensityBuffer.createUnpooled(count);
        DensityBuffer weirdBuf = DensityBuffer.createUnpooled(count);

        sampler.temperature().sampleVolume(tempBuf, volume);
        sampler.humidity().sampleVolume(humBuf, volume);
        sampler.continentalness().sampleVolume(contBuf, volume);
        sampler.erosion().sampleVolume(erosBuf, volume);
        sampler.depth().sampleVolume(depthBuf, volume);
        sampler.weirdness().sampleVolume(weirdBuf, volume);

        float[] temp = tempBuf instanceof DensityBufferAccess a ? a.gpucraft$rawValues() : tempBuf.asArrayUnsafe();
        float[] hum = humBuf instanceof DensityBufferAccess a ? a.gpucraft$rawValues() : humBuf.asArrayUnsafe();
        float[] cont = contBuf instanceof DensityBufferAccess a ? a.gpucraft$rawValues() : contBuf.asArrayUnsafe();
        float[] eros = erosBuf instanceof DensityBufferAccess a ? a.gpucraft$rawValues() : erosBuf.asArrayUnsafe();
        float[] depth = depthBuf instanceof DensityBufferAccess a ? a.gpucraft$rawValues() : depthBuf.asArrayUnsafe();
        float[] weird = weirdBuf instanceof DensityBufferAccess a ? a.gpucraft$rawValues() : weirdBuf.asArrayUnsafe();

        HybridUnisonDispatcher.BiomeBatchResult res = selection.customRTree() != null
                ? disp.tryResolveBiomesFromTree(selection.customRTree(), temp, hum, cont, eros, depth, weird, count)
                : disp.tryResolveBiomes(selection.standardList(), temp, hum, cont, eros, depth, weird, count);

        MultiNoiseBiomeSource self = (MultiNoiseBiomeSource) (Object) this;
        BiomeCompatBridge.BiolithPlacementHandle biolith = BiomeCompatBridge.resolveBiolithPlacement(self);

        if (res != null) {
            java.util.List<Holder<Biome>> leaves = res.leaves();
            int[] indices = res.indices();
            boolean checkDeferred = selection.checkDeferredPlaceholder();
            if (!checkDeferred && biolith == null) {
                // Fast path: non-Overworld/Nether dimensions (zero post-processing overhead)
                cir.setReturnValue((qx, qy, qz) -> {
                    int idx = volume.indexUnchecked(qx - minQuartX, qy - minQuartY, qz - minQuartZ);
                    return leaves.get(indices[idx]);
                });
            } else {
                // Bit-exact TerraBlender DEFERRED_PLACEHOLDER + Biolith replacement/sub-biome path
                final NoiseBiomeResolver[] lazyFallback = new NoiseBiomeResolver[1];
                cir.setReturnValue((qx, qy, qz) -> {
                    int idx = volume.indexUnchecked(qx - minQuartX, qy - minQuartY, qz - minQuartZ);
                    Holder<Biome> biome = leaves.get(indices[idx]);
                    if (checkDeferred && BiomeCompatBridge.isDeferredPlaceholder(biome)) {
                        NoiseBiomeResolver fb = lazyFallback[0];
                        if (fb == null) {
                            fb = self.createResolver(sampler);
                            lazyFallback[0] = fb;
                        }
                        return fb.getNoiseBiome(qx, qy, qz);
                    }
                    if (biolith != null) {
                        Holder<Biome> applied = BiomeCompatBridge.applyBiolithOrNullForSubBiome(biolith, qx, qy, qz, biome);
                        if (applied != null) {
                            return applied;
                        }
                        NoiseBiomeResolver fb = lazyFallback[0];
                        if (fb == null) {
                            fb = self.createResolver(sampler);
                            lazyFallback[0] = fb;
                        }
                        return fb.getNoiseBiome(qx, qy, qz);
                    }
                    return biome;
                });
            }
            return;
        }

        // GPU busy / fallback: only use fast CPU reuse when no TerraBlender/Biolith post-processing applies
        if (selection.customRTree() == null && biolith == null) {
            cir.setReturnValue((qx, qy, qz) -> {
                int idx = volume.indexUnchecked(qx - minQuartX, qy - minQuartY, qz - minQuartZ);
                return this.getNoiseBiome(Climate.target(
                        temp[idx], hum[idx], cont[idx], eros[idx], depth[idx], weird[idx]));
            });
        }
    }
}
