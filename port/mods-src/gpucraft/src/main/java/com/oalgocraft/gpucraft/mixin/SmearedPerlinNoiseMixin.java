package com.oalgocraft.gpucraft.mixin;

import com.oalgocraft.gpucraft.GpuCraft;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.SmearedPerlinNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmearedPerlinNoise.class)
public abstract class SmearedPerlinNoiseMixin {
    @Inject(method = "addToVolume", at = @At("HEAD"), cancellable = true)
    private void gpucraft$tryGpuAddToVolume(
            DensityBuffer buffer,
            DensityVolume volume,
            double xzScale,
            double yScale,
            float amplitude,
            CallbackInfo ci
    ) {
        if (GpuCraft.TERRAIN_ENGINE.tryAddToVolume((Noise) (Object) this, buffer, volume, xzScale, yScale, amplitude)) {
            ci.cancel();
        }
    }
}
