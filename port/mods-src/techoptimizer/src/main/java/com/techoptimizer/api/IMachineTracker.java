package com.techoptimizer.api;

import java.util.Collection;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Client-side tracker that evaluates BlockEntities and maintains visual LOD/culling state.
 */
public interface IMachineTracker {
    VisualDecision evaluateBlockEntity(BlockEntity blockEntity, double cameraX, double cameraY, double cameraZ, boolean inFrustum);

    Optional<TrackedMachineState> getTrackedState(BlockPos pos);

    Collection<TrackedMachineState> getAllTrackedStates();

    void onClientTick(long clientTick);

    void clear();
}
