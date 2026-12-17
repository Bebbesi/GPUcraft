package com.techoptimizer.mixin.client;

import com.techoptimizer.TechOptimizerCore;
import com.techoptimizer.api.IManagerRegistry;
import com.techoptimizer.api.IRenderOptimizer;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-only Mixin for {@link ParticleEngine}.
 * <p>
 * Suppresses non-essential particles spawned inside or adjacent to LOD1-LOD3 or occluded
 * tech machines via {@link IRenderOptimizer#shouldSpawnParticle(double, double, double)}.
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Inject(
        method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void techoptimizer$onCreateParticle(
        ParticleOptions options,
        double x,
        double y,
        double z,
        double xa,
        double ya,
        double za,
        CallbackInfoReturnable<@Nullable Particle> cir
    ) {
        IManagerRegistry registry = TechOptimizerCore.getRegistryIfPresent().orElse(null);
        if (registry == null) {
            return;
        }
        IRenderOptimizer optimizer = registry.getRenderOptimizer().orElse(null);
        if (optimizer == null) {
            return;
        }
        if (!optimizer.shouldSpawnParticle(x, y, z)) {
            cir.setReturnValue(null);
        }
    }
}
