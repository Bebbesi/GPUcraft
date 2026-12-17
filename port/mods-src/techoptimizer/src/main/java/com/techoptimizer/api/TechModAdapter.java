package com.techoptimizer.api;

import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Read-only client adapter providing mod-specific classification and visual hints.
 * Implementations must never alter server logic, ticks, or simulation state.
 */
public interface TechModAdapter {
    /**
     * @return the mod ID this adapter handles (e.g., "mekanism", "ae2", "create").
     */
    String getModId();

    /**
     * @return true if the target mod is loaded in the current client environment.
     */
    boolean isAvailable();

    /**
     * Classifies a BlockEntity from this mod into a {@link TechMachineCategory}.
     */
    TechMachineCategory classify(BlockEntity blockEntity);

    /**
     * @return true if the BlockEntity currently has active visual animations worth rendering.
     */
    default boolean hasActiveVisualAnimation(BlockEntity blockEntity) {
        return true;
    }

    /**
     * @return true if the BlockEntity is visually critical and should resist aggressive culling.
     */
    default boolean isCriticalVisualBlockEntity(BlockEntity blockEntity) {
        return false;
    }
}
