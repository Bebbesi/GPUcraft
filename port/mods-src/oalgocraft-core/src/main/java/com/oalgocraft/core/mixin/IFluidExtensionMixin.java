package com.oalgocraft.core.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.extensions.IFluidExtension;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents {@link IllegalStateException} when {@link IFluidExtension#getBucket} resolves a fluid
 * whose {@link Fluid#getBucket()} {@link ResourceKey} is missing/unbound in
 * {@link BuiltInRegistries#ITEM} (e.g. {@code deep_aether:placeable_poison_bucket} queried by
 * Create's {@code SpoutCategory} via {@code BucketResourceHandler.update}). Returning
 * {@link ItemStack#EMPTY} maps cleanly to {@code ItemResource.EMPTY} so
 * {@code ItemAccessResourceHandler.insert} rejects the fill ({@code 0}) without consuming the
 * container.
 */
@Mixin(IFluidExtension.class)
public interface IFluidExtensionMixin {
    @Inject(
            method = "getBucket(Lnet/neoforged/neoforge/fluids/FluidStack;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oalgocraft$guardMissingBucketForStack(
            FluidStack fluidStack,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (this instanceof Fluid fluid) {
            ResourceKey<Item> key = fluid.getBucket();
            if (key == null || BuiltInRegistries.ITEM.getOptional(key).isEmpty()) {
                cir.setReturnValue(ItemStack.EMPTY);
            }
        }
    }

    @Inject(
            method = "getBucket(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oalgocraft$guardMissingBucketForState(
            BlockGetter level,
            BlockPos pos,
            FluidState fluidState,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (this instanceof Fluid fluid) {
            ResourceKey<Item> key = fluid.getBucket();
            if (key == null || BuiltInRegistries.ITEM.getOptional(key).isEmpty()) {
                cir.setReturnValue(ItemStack.EMPTY);
            }
        }
    }
}
