package com.oalgocraft.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import com.oalgocraft.core.client.InputKeyGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;

/**
 * Prevents {@link IndexOutOfBoundsException} in {@link InputConstants#isKeyDown(int)} when a
 * legacy GLFW {@code -1} (or out-of-range) key code is queried against SDL3's
 * {@code SDL_GetKeyboardState()} buffer (where {@code UNKNOWN} is {@code 0}).
 */
@Mixin(InputConstants.class)
public abstract class InputConstantsMixin {
    @WrapOperation(
            method = "isKeyDown(I)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/nio/ByteBuffer;get(I)B"
            )
    )
    private static byte oalgocraft$boundsCheckKeyboardState(
            ByteBuffer keyboardState,
            int key,
            Operation<Byte> original
    ) {
        if (!InputKeyGuard.isInBounds(keyboardState, key)) {
            return 0;
        }
        return original.call(keyboardState, key);
    }
}
