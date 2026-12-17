package com.techoptimizer.api;

import net.minecraft.core.BlockPos;

/**
 * Immutable client-side visual tracking snapshot for a single BlockEntity.
 */
public record TrackedMachineState(
    BlockPos pos,
    String blockEntityId,
    String modId,
    TechMachineCategory category,
    double distanceSq,
    LodLevel lodLevel,
    int updateIntervalTicks,
    long lastVisualUpdateTick,
    boolean visibleInFrustum,
    boolean occluded,
    boolean whitelisted,
    boolean blacklisted
) {
    public TrackedMachineState withVisualDecision(
        LodLevel newLod,
        int newInterval,
        long newLastUpdateTick,
        boolean newVisibleInFrustum,
        boolean newOccluded
    ) {
        return new TrackedMachineState(
            pos,
            blockEntityId,
            modId,
            category,
            distanceSq,
            newLod,
            newInterval,
            newLastUpdateTick,
            newVisibleInFrustum,
            newOccluded,
            whitelisted,
            blacklisted
        );
    }
}
