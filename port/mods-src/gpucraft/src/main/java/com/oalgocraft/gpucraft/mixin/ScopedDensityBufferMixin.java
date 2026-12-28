package com.oalgocraft.gpucraft.mixin;

import com.oalgocraft.gpucraft.gpu.DensityBufferAccess;
import net.minecraft.world.level.levelgen.densityfunction.ScopedDensityBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears {@code gpucraft$allZero} whenever a pooled {@link ScopedDensityBuffer} is restored with a
 * new active size, preventing stale non-zero tail elements from bypassing GPU accumulation if a
 * caller omits {@code fill(0.0F)} after pool reuse.
 */
@Mixin(ScopedDensityBuffer.class)
public abstract class ScopedDensityBufferMixin {
    @Inject(method = "restore(I)V", at = @At("TAIL"))
    private void gpucraft$onRestore(int size, CallbackInfo ci) {
        ((DensityBufferAccess) this).gpucraft$markDirty();
    }
}
