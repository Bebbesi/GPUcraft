package com.oalgocraft.core.network;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.network.filters.GenericPacketSplitter;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.payload.SplitPacketPayload;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class LoginAndSplitterMixinTest {
    @Test
    void genericPacketSplitterHandleIgnoresNullContextAndNullChannelHandlerContext() throws Exception {
        Method handle = GenericPacketSplitter.class.getDeclaredMethod(
                "handle",
                SplitPacketPayload.class,
                IPayloadContext.class
        );
        assertTrue(Modifier.isStatic(handle.getModifiers()));
        assertSame(void.class, handle.getReturnType());
        handle.setAccessible(true);

        AtomicInteger ctxCalls = new AtomicInteger();
        IPayloadContext closedContext = (IPayloadContext) Proxy.newProxyInstance(
                IPayloadContext.class.getClassLoader(),
                new Class<?>[]{IPayloadContext.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("channelHandlerContext".equals(name)) {
                        ctxCalls.incrementAndGet();
                        return null;
                    }
                    if ("toString".equals(name)) {
                        return "ClosedTestPayloadContext";
                    }
                    if ("hashCode".equals(name)) {
                        return System.identityHashCode(proxy);
                    }
                    if ("equals".equals(name)) {
                        return proxy == args[0];
                    }
                    throw new AssertionError("Unexpected IPayloadContext call after null channelHandlerContext: " + name);
                }
        );

        assertDoesNotThrow(() -> handle.invoke(null, null, null));
        assertDoesNotThrow(() -> handle.invoke(null, null, closedContext));
        assertEquals(1, ctxCalls.get());
    }

    @Test
    void clientPacketListenerLoginTargetsMatchNeoForge26_4() throws Exception {
        Method handleLogin = ClientPacketListener.class.getDeclaredMethod(
                "handleLogin",
                ClientboundLoginPacket.class
        );
        assertFalse(Modifier.isStatic(handleLogin.getModifiers()));
        assertSame(void.class, handleLogin.getReturnType());

        Method firePlayerLogin = ClientHooks.class.getDeclaredMethod(
                "firePlayerLogin",
                MultiPlayerGameMode.class,
                LocalPlayer.class,
                Connection.class
        );
        assertTrue(Modifier.isStatic(firePlayerLogin.getModifiers()));
        assertSame(void.class, firePlayerLogin.getReturnType());

        Method playerId = ClientboundLoginPacket.class.getDeclaredMethod("playerId");
        assertNotNull(playerId);
        assertSame(int.class, playerId.getReturnType());

        Method setId = LocalPlayer.class.getMethod("setId", int.class);
        assertSame(Entity.class, setId.getDeclaringClass());
    }
}
