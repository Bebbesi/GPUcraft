package com.techoptimizer.mixin.client;

import com.techoptimizer.TechOptimizerCore;
import com.techoptimizer.api.IManagerRegistry;
import com.techoptimizer.api.IRenderOptimizer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-only Mixin for {@link BlockEntityRenderDispatcher}.
 * <p>
 * Intercepts purely visual render-state extraction to apply occlusion culling,
 * LOD suspension, adaptive visual update throttling, and animation {@code partialTick}
 * interpolation via {@link IRenderOptimizer}. Never modifies BlockEntity state or logic ticks.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    private static final String TARGET_TRY_EXTRACT =
        "tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;"
            + "FLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;"
            + "ZLnet/minecraft/client/renderer/culling/Frustum;)"
            + "Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;";

    @Inject(method = TARGET_TRY_EXTRACT, at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity, S extends BlockEntityRenderState> void techoptimizer$onTryExtractRenderState(
        E blockEntity,
        float partialTicks,
        ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress,
        boolean isGloballyRendered,
        @Nullable Frustum frustum,
        CallbackInfoReturnable<@Nullable S> cir
    ) {
        if (blockEntity == null || isGloballyRendered) {
            return;
        }
        IManagerRegistry registry = TechOptimizerCore.getRegistryIfPresent().orElse(null);
        if (registry == null) {
            return;
        }
        IRenderOptimizer optimizer = registry.getRenderOptimizer().orElse(null);
        if (optimizer == null) {
            return;
        }
        if (!optimizer.shouldExtractBlockEntity(blockEntity, frustum)) {
            cir.setReturnValue(null);
        }
    }

    @ModifyVariable(method = TARGET_TRY_EXTRACT, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float techoptimizer$adjustPartialTicks(
        float partialTicks,
        BlockEntity blockEntity,
        float originalPartialTicks,
        ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress,
        boolean isGloballyRendered,
        @Nullable Frustum frustum
    ) {
        if (blockEntity == null || isGloballyRendered) {
            return partialTicks;
        }
        IManagerRegistry registry = TechOptimizerCore.getRegistryIfPresent().orElse(null);
        if (registry == null) {
            return partialTicks;
        }
        IRenderOptimizer optimizer = registry.getRenderOptimizer().orElse(null);
        if (optimizer == null) {
            return partialTicks;
        }
        return optimizer.shouldAnimateBlockEntity(blockEntity) ? partialTicks : 0.0f;
    }
}
