package com.oalgocraft.core.client;

import java.nio.ByteBuffer;

/**
 * Pure-Java bounds check for MC 26.4's SDL3 keyboard state buffer lookup in
 * {@code InputConstants.isKeyDown(int)}.
 *
 * <p>SDL3 defines {@code UNKNOWN} as {@code 0}, whereas legacy GLFW {@code options.txt} bindings
 * store unbound keys as {@code -1}. Passing a negative index or an index {@code >= state.limit()}
 * to {@link ByteBuffer#get(int)} throws {@link IndexOutOfBoundsException}.
 */
public final class InputKeyGuard {
    private InputKeyGuard() {
    }

    public static boolean isInBounds(ByteBuffer keyboardState, int key) {
        return keyboardState != null && key >= 0 && key < keyboardState.limit();
    }

    public static byte readKeyState(ByteBuffer keyboardState, int key) {
        return isInBounds(keyboardState, key) ? keyboardState.get(key) : 0;
    }
}
