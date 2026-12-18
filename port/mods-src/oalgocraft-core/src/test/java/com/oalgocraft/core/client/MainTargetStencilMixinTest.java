package com.oalgocraft.core.client;

import com.mojang.blaze3d.pipeline.MainTarget;
import com.mojang.renderpearl.api.GpuFormat;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ConfigureMainRenderTargetEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MainTargetStencilMixinTest {
    @Test
    void configureMainRenderTargetEventDefaultsFalseAndMatchesNeoForge26_4() throws Exception {
        ConfigureMainRenderTargetEvent event = new ConfigureMainRenderTargetEvent();
        assertFalse(event.isStencilEnabled());

        Method enableStencil = ConfigureMainRenderTargetEvent.class.getDeclaredMethod("enableStencil");
        assertTrue(Modifier.isPublic(enableStencil.getModifiers()));
        assertFalse(Modifier.isStatic(enableStencil.getModifiers()));
        assertSame(void.class, enableStencil.getReturnType());

        Method isStencilEnabled = ConfigureMainRenderTargetEvent.class.getDeclaredMethod("isStencilEnabled");
        assertTrue(Modifier.isPublic(isStencilEnabled.getModifiers()));
        assertFalse(Modifier.isStatic(isStencilEnabled.getModifiers()));
        assertSame(boolean.class, isStencilEnabled.getReturnType());
    }

    @Test
    void clientHooksInstantiateMainTargetSignatureMatchesNeoForge26_4() throws Exception {
        Method instantiate = ClientHooks.class.getDeclaredMethod("instantiateMainTarget", int.class, int.class);
        assertTrue(Modifier.isPublic(instantiate.getModifiers()));
        assertTrue(Modifier.isStatic(instantiate.getModifiers()));
        assertSame(MainTarget.class, instantiate.getReturnType());

        Method getStencilFormat = ClientHooks.class.getDeclaredMethod("getStencilFormat");
        assertTrue(Modifier.isPublic(getStencilFormat.getModifiers()));
        assertTrue(Modifier.isStatic(getStencilFormat.getModifiers()));
        assertSame(GpuFormat.class, getStencilFormat.getReturnType());

        assertNotNull(GpuFormat.D32_FLOAT);
        assertFalse(GpuFormat.D32_FLOAT.hasStencilAspect());
    }
}
