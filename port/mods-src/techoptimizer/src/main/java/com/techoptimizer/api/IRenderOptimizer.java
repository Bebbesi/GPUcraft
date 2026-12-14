package com.techoptimizer.api;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Client-side visual optimization coordinator for BlockEntity extraction, animations, and particles.
 */
public interface IRenderOptimizer {
    boolean shouldExtractBlockEntity(BlockEntity blockEntity, @Nullable Frustum frustum);

    boolean shouldAnimateBlockEntity(BlockEntity blockEntity);

    boolean shouldSpawnParticle(double x, double y, double z);

    PerformanceSnapshot getSnapshot();

    void resetFrameCounters();
}
