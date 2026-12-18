package com.oalgocraft.core.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.AskServer;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.minecraft.commands.suggestions.SerializableCustomSuggestion;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestLiteralString;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.neoforged.neoforge.client.ClientCommandHandler;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class LegacySuggestionAdapterTest {
    @Test
    void wrapsRawProviderIntoNonSealedServerOnlyCustomSuggestion() {
        assertTrue(CustomSuggestion.class.isSealed());
        assertFalse(ServerOnlyCustomSuggestion.class.isSealed());

        SuggestionProvider<Object> raw = (ctx, builder) -> builder.suggest("alpha").buildFuture();
        CustomSuggestion wrapped = LegacySuggestionAdapter.wrap(raw);
        assertInstanceOf(ServerOnlyCustomSuggestion.class, wrapped);

        SerializableCustomSuggestion serializable = wrapped.serializable();
        SuggestLiteralString literal = assertInstanceOf(SuggestLiteralString.class, serializable);
        assertTrue(literal.values().isEmpty());
        assertNotEquals(AskServer.TYPE, literal.type());

        SuggestionProvider<SuggestionContext> brigadier = wrapped.toBrigadier();
        assertInstanceOf(CustomSuggestion.BrigadierWrapper.class, brigadier);
        assertSame(wrapped, CustomSuggestion.unwrapOrThrow(brigadier));
    }

    @Test
    void passesThroughBrigadierWrapperAndDirectCustomSuggestionAndHandlesNull() {
        assertNull(LegacySuggestionAdapter.wrap(null));
        assertInstanceOf(SuggestLiteralString.class, LegacySuggestionAdapter.EMPTY);

        SuggestLiteralString real = new SuggestLiteralString(List.of("one", "two"));
        assertSame(real, LegacySuggestionAdapter.wrap(real.toBrigadier()));
        assertSame(real, LegacySuggestionAdapter.wrap((SuggestionProvider<?>) real.toBrigadier()));
    }

    @Test
    void delegatesBothGenerateOverloadsWithoutTouchingServer() throws Exception {
        SuggestionContext clientContext = (SuggestionContext) Proxy.newProxyInstance(
                SuggestionContext.class.getClassLoader(),
                new Class<?>[]{SuggestionContext.class},
                (proxy, method, args) -> {
                    if ("server".equals(method.getName())) {
                        throw new AssertionError("SuggestionContext.server() must not be called on client");
                    }
                    if ("toString".equals(method.getName())) {
                        return "TestClientSuggestionContext";
                    }
                    if ("hashCode".equals(method.getName())) {
                        return System.identityHashCode(proxy);
                    }
                    if ("equals".equals(method.getName())) {
                        return proxy == args[0];
                    }
                    return null;
                }
        );

        CommandContext<SuggestionContext> ctx = new CommandContext<>(
                clientContext,
                "/test ",
                Map.of(),
                null,
                null,
                List.of(),
                StringRange.at(0),
                null,
                null,
                false
        );

        SuggestionProvider<Object> raw = (c, b) -> {
            assertSame(ctx, c);
            return b.suggest("alpha").suggest("beta").buildFuture();
        };
        ServerOnlyCustomSuggestion adapted = (ServerOnlyCustomSuggestion) LegacySuggestionAdapter.wrap(raw);

        Suggestions from2Arg = adapted.generate(ctx, new SuggestionsBuilder("/test ", 6)).join();
        Suggestions from3Arg = adapted.generate(null, ctx, new SuggestionsBuilder("/test ", 6)).join();
        Suggestions fromBrigadier = adapted.<SuggestionContext>toBrigadier()
                .getSuggestions(ctx, new SuggestionsBuilder("/test ", 6))
                .join();

        List<String> expected = List.of("alpha", "beta");
        assertEquals(expected, from2Arg.getList().stream().map(Suggestion::getText).toList());
        assertEquals(expected, from3Arg.getList().stream().map(Suggestion::getText).toList());
        assertEquals(expected, fromBrigadier.getList().stream().map(Suggestion::getText).toList());
    }

    @Test
    void clientCommandHandlerMergeLambdaExists() throws Exception {
        Method m = ClientCommandHandler.class.getDeclaredMethod("lambda$mergeServerCommands$1", SuggestionProvider.class);
        assertNotNull(m);
        assertEquals(SuggestionProvider.class, m.getReturnType());
    }

    @Test
    void wrapToBrigadierWrapsRawAndNullSafely() {
        SuggestionProvider<Object> raw = (ctx, builder) -> builder.suggest("x").buildFuture();
        CustomSuggestion.BrigadierWrapper<SuggestionContext> wrapped = LegacySuggestionAdapter.wrapToBrigadier(raw);
        assertInstanceOf(LegacySuggestionAdapter.class, wrapped.suggestion());
        assertSame(LegacySuggestionAdapter.EMPTY, LegacySuggestionAdapter.wrapToBrigadier(null).suggestion());
    }

    @Test
    void companionMixinsApplyToClientboundCommandsPacketAndSuggestionNodeConverter() throws Exception {
        // Verify ClientboundCommandsPacket loads cleanly with ClientboundCommandsPacketMixin applied.
        assertNotNull(ClientboundCommandsPacket.class.getDeclaredMethods());

        // Verify SuggestionBox$SuggestionNodeConverter converts a raw SuggestionProvider via SuggestionBoxMixin.
        Class<?> converterClass = Class.forName("net.minecraft.commands.SuggestionBox$SuggestionNodeConverter");
        Constructor<?> ctor = converterClass.getDeclaredConstructor();
        ctor.setAccessible(true);
        Object converter = ctor.newInstance();
        Method convert = converterClass.getDeclaredMethod("convert", SuggestionProvider.class);
        convert.setAccessible(true);

        SuggestionProvider<CommandSourceStack> raw = (ctx, builder) -> builder.suggest("srv").buildFuture();
        Object result = convert.invoke(converter, raw);
        CustomSuggestion.BrigadierWrapper<?> wrapper = assertInstanceOf(CustomSuggestion.BrigadierWrapper.class, result);
        assertInstanceOf(LegacySuggestionAdapter.class, wrapper.suggestion());

        // Existing BrigadierWrapper passes through untouched.
        SuggestLiteralString literal = new SuggestLiteralString(List.of("ok"));
        SuggestionProvider<CommandSourceStack> existing = literal.toBrigadier();
        assertSame(existing, convert.invoke(converter, existing));
    }
}
