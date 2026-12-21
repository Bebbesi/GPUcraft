package com.oalgocraft.gpucraft.mixin;

import com.oalgocraft.gpucraft.gpu.DensityBufferAccess;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DensityBuffer.class)
public abstract class DensityBufferMixin implements DensityBufferAccess {
    @Shadow
    protected float[] values;

    @Unique
    private boolean gpucraft$allZero;

    @Inject(method = "<init>(I)V", at = @At("TAIL"))
    private void gpucraft$initZero(int size, CallbackInfo ci) {
        this.gpucraft$allZero = true;
    }

    @Inject(method = "<init>([FI)V", at = @At("TAIL"))
    private void gpucraft$initWrapped(float[] values, int size, CallbackInfo ci) {
        this.gpucraft$allZero = false;
    }

    @Inject(method = "fill(F)V", at = @At("TAIL"))
    private void gpucraft$onFill(float value, CallbackInfo ci) {
        // Require exact IEEE-754 +0.0f bit pattern (0x00000000), never -0.0f
        this.gpucraft$allZero = Float.floatToRawIntBits(value) == 0;
    }

    @Inject(method = "set(IF)V", at = @At("HEAD"))
    private void gpucraft$onSet(int index, float value, CallbackInfo ci) {
        this.gpucraft$allZero = false;
    }

    @Inject(method = "setRange(IIF)V", at = @At("HEAD"))
    private void gpucraft$onSetRange(int from, int to, float value, CallbackInfo ci) {
        this.gpucraft$allZero = false;
    }

    @Inject(method = "addTo(IF)V", at = @At("HEAD"))
    private void gpucraft$onAddTo(int index, float delta, CallbackInfo ci) {
        this.gpucraft$allZero = false;
    }

    @Inject(method = "copyFrom(Lnet/minecraft/world/level/levelgen/densityfunction/DensityBuffer;)V", at = @At("HEAD"))
    private void gpucraft$onCopyFrom1(DensityBuffer other, CallbackInfo ci) {
        this.gpucraft$allZero = false;
    }

    @Inject(method = "copyFrom(Lnet/minecraft/world/level/levelgen/densityfunction/DensityBuffer;III)V", at = @At("HEAD"))
    private void gpucraft$onCopyFrom4(DensityBuffer other, int srcOffset, int dstOffset, int count, CallbackInfo ci) {
        this.gpucraft$allZero = false;
    }

    @Inject(method = "asArrayUnsafe()[F", at = @At("HEAD"))
    private void gpucraft$onAsArrayUnsafe(CallbackInfoReturnable<float[]> cir) {
        this.gpucraft$allZero = false;
    }

    @Inject(method = "slice(I)Lnet/minecraft/world/level/levelgen/densityfunction/DensityBuffer;", at = @At("HEAD"))
    private void gpucraft$onSlice(int size, CallbackInfoReturnable<DensityBuffer> cir) {
        this.gpucraft$allZero = false;
    }

    @Override
    @Unique
    public boolean gpucraft$isAllZero() {
        return this.gpucraft$allZero;
    }

    @Override
    @Unique
    public void gpucraft$markDirty() {
        this.gpucraft$allZero = false;
    }

    @Override
    @Unique
    public float[] gpucraft$rawValues() {
        return this.values;
    }
}
