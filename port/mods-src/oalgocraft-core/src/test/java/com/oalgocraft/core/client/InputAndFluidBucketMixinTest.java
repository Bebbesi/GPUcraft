package com.oalgocraft.core.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.EmptyFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.BucketResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import sun.misc.Unsafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class InputAndFluidBucketMixinTest {
    @Test
    void inputKeyGuardRejectsNegativeOutOfRangeAndNullWithoutThrowing() {
        ByteBuffer state = ByteBuffer.wrap(new byte[]{0, 1, 0, 1});
        assertFalse(InputKeyGuard.isInBounds(null, 0));
        assertEquals(0, InputKeyGuard.readKeyState(null, -1));

        assertFalse(InputKeyGuard.isInBounds(state, -1));
        assertEquals(0, InputKeyGuard.readKeyState(state, -1));
        assertFalse(InputKeyGuard.isInBounds(state, Integer.MIN_VALUE));
        assertEquals(0, InputKeyGuard.readKeyState(state, Integer.MIN_VALUE));

        assertFalse(InputKeyGuard.isInBounds(state, 4));
        assertEquals(0, InputKeyGuard.readKeyState(state, 4));
        assertFalse(InputKeyGuard.isInBounds(state, 99999));
        assertEquals(0, InputKeyGuard.readKeyState(state, 99999));

        assertTrue(InputKeyGuard.isInBounds(state, 0));
        assertEquals(0, InputKeyGuard.readKeyState(state, 0));
        assertTrue(InputKeyGuard.isInBounds(state, 1));
        assertEquals(1, InputKeyGuard.readKeyState(state, 1));

        // Respects ByteBuffer.limit() rather than capacity().
        state.limit(2);
        assertFalse(InputKeyGuard.isInBounds(state, 3));
        assertEquals(0, InputKeyGuard.readKeyState(state, 3));
    }

    @Test
    void inputConstantsIsKeyDownSignatureMatchesNeoForge26_4() throws Exception {
        Method isKeyDown = InputConstants.class.getDeclaredMethod("isKeyDown", int.class);
        assertTrue(Modifier.isPublic(isKeyDown.getModifiers()));
        assertTrue(Modifier.isStatic(isKeyDown.getModifiers()));
        assertSame(boolean.class, isKeyDown.getReturnType());
    }

    private static final ResourceKey<Item> MISSING_BUCKET_KEY = ResourceKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath("oalgocraft", "missing_test_bucket")
    );

    private static final class MissingBucketFluid extends EmptyFluid {
        private MissingBucketFluid() {
            super(Fluid.Properties.of());
        }

        @Override
        public ResourceKey<Item> getBucket() {
            return MISSING_BUCKET_KEY;
        }
    }

    private static final class NullBucketFluid extends EmptyFluid {
        private NullBucketFluid() {
            super(Fluid.Properties.of());
        }

        @Override
        public ResourceKey<Item> getBucket() {
            return null;
        }
    }

    private static <T> T allocateWithoutInit(Class<T> type) throws Exception {
        Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        Unsafe unsafe = (Unsafe) theUnsafe.get(null);
        return type.cast(unsafe.allocateInstance(type));
    }

    @Test
    void fluidExtensionGetBucketReturnsEmptyForMissingOrNullBucketKey() throws Exception {
        // Bypass Fluid.<init> because BuiltInRegistries.FLUID is already frozen during unitTest.
        Fluid missingBucketFluid = allocateWithoutInit(MissingBucketFluid.class);
        Fluid nullBucketFluid = allocateWithoutInit(NullBucketFluid.class);

        assertSame(ItemStack.EMPTY, missingBucketFluid.getBucket(FluidStack.EMPTY));
        assertSame(ItemStack.EMPTY, missingBucketFluid.getBucket(null, BlockPos.ZERO, Fluids.EMPTY.defaultFluidState()));
        assertSame(ItemStack.EMPTY, nullBucketFluid.getBucket(FluidStack.EMPTY));
        assertSame(ItemStack.EMPTY, nullBucketFluid.getBucket(null, BlockPos.ZERO, Fluids.EMPTY.defaultFluidState()));

        // Valid vanilla fluids pass through the guard untouched (in standalone unitTest without a
        // booted server, BuiltInRegistries.ITEM holders do not have components bound yet, so
        // reaching ItemStack.<init>'s "Components not bound yet" NPE proves the mixin did not cancel).
        assertEquals(Items.WATER_BUCKET, BuiltInRegistries.ITEM.getOptional(Fluids.WATER.getBucket()).orElse(null));
        assertWaterPassesThrough(Fluids.WATER::getBucket, FluidStack.EMPTY);
        try {
            assertTrue(Fluids.WATER.getBucket(null, BlockPos.ZERO, Fluids.WATER.defaultFluidState()).is(Items.WATER_BUCKET));
        } catch (NullPointerException expected) {
            assertEquals("Components not bound yet", expected.getMessage());
        }
        assertEquals(Items.AIR, BuiltInRegistries.ITEM.getOptional(Fluids.EMPTY.getBucket()).orElse(null));
    }

    private static void assertWaterPassesThrough(
            java.util.function.Function<FluidStack, ItemStack> getter,
            FluidStack stack
    ) {
        try {
            assertTrue(getter.apply(stack).is(Items.WATER_BUCKET));
        } catch (NullPointerException expected) {
            assertEquals("Components not bound yet", expected.getMessage());
        }
    }

    @Test
    void bucketResourceHandlerTreatsEmptyBucketStackAsEmptyItemResource() throws Exception {
        ItemResource empty = ItemResource.of(ItemStack.EMPTY);
        assertTrue(empty.isEmpty());
        assertSame(ItemResource.EMPTY, empty);

        Method update = BucketResourceHandler.class.getDeclaredMethod(
                "update",
                ItemResource.class,
                int.class,
                FluidResource.class,
                int.class
        );
        assertSame(ItemResource.class, update.getReturnType());
    }
}
