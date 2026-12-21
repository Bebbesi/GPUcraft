package com.oalgocraft.gpucraft.gpu;

/**
 * Duck interface mixed into {@code net.minecraft.world.level.levelgen.densityfunction.DensityBuffer}
 * to track exact all-+0.0f zero state and expose the backing {@code float[]} without clearing the flag.
 */
public interface DensityBufferAccess {
    boolean gpucraft$isAllZero();

    void gpucraft$markDirty();

    float[] gpucraft$rawValues();
}
