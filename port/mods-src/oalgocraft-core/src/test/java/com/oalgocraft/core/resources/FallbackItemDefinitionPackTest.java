package com.oalgocraft.core.resources;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceFilterSection;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class FallbackItemDefinitionPackTest {
    @Test
    void synthesizesItemThenBlockModelsAndSkipsExistingOrUnrequested() throws IOException {
        Identifier existingDef = Identifier.fromNamespaceAndPath("create", "items/wrench.json");
        Identifier existingItemModel = Identifier.fromNamespaceAndPath("create", "models/item/wrench.json");
        Identifier legacyItemModel = Identifier.fromNamespaceAndPath("create", "models/item/cogwheel.json");
        Identifier nestedItemModel = Identifier.fromNamespaceAndPath("goety", "models/item/jei_dummy/none.json");
        Identifier templateModel = Identifier.fromNamespaceAndPath("goety", "models/item/template_hammer.json");
        Identifier blockOnlyModel = Identifier.fromNamespaceAndPath("primity", "models/block/loose_flint.json");
        Identifier bothBlockModel = Identifier.fromNamespaceAndPath("primity", "models/block/both.json");
        Identifier bothItemModel = Identifier.fromNamespaceAndPath("primity", "models/item/both.json");
        Identifier vanillaItemModel = Identifier.fromNamespaceAndPath("minecraft", "models/item/custom_test.json");

        AtomicBoolean closedBase = new AtomicBoolean();
        StubPack basePack = new StubPack("mod/base", Map.of(
                existingDef, "{\"model\":{\"type\":\"minecraft:empty\"}}",
                existingItemModel, "{}",
                legacyItemModel, "{}",
                nestedItemModel, "{}",
                templateModel, "{}",
                blockOnlyModel, "{}",
                bothBlockModel, "{}",
                vanillaItemModel, "{}"
        ), closedBase);
        // Later pack provides models/item/both.json, which must beat earlier pack's models/block/both.json.
        StubPack overridePack = new StubPack("mod/override", Map.of(bothItemModel, "{}"), new AtomicBoolean());

        Set<Identifier> requested = Set.of(
                Identifier.fromNamespaceAndPath("create", "wrench"),
                Identifier.fromNamespaceAndPath("create", "cogwheel"),
                Identifier.fromNamespaceAndPath("goety", "jei_dummy/none"),
                Identifier.fromNamespaceAndPath("primity", "loose_flint"),
                Identifier.fromNamespaceAndPath("primity", "both"),
                Identifier.fromNamespaceAndPath("primity", "completely_missing"),
                Identifier.fromNamespaceAndPath("minecraft", "custom_test")
        );

        List<PackResources> packs = FallbackItemDefinitionPack.prependIfNeeded(List.of(basePack, overridePack), requested);
        assertEquals(3, packs.size());
        FallbackItemDefinitionPack fallback = assertInstanceOf(FallbackItemDefinitionPack.class, packs.get(0));
        assertSame(basePack, packs.get(1));
        assertSame(overridePack, packs.get(2));
        // Idempotent if called again.
        assertSame(packs, FallbackItemDefinitionPack.prependIfNeeded(packs, requested));

        assertEquals(Set.of("create", "goety", "primity"), fallback.getNamespaces(PackType.CLIENT_RESOURCES));
        assertTrue(fallback.getNamespaces(PackType.SERVER_DATA).isEmpty());
        assertEquals(Optional.empty(), fallback.knownPackInfo());
        assertTrue(fallback.isHidden());
        assertNull(fallback.getMetadataSection(ResourceFilterSection.TYPE));
        assertNull(fallback.getRootResource("pack.mcmeta"));

        // Existing items/wrench.json and unrequested template and missing/vanilla are NOT synthesized.
        assertNull(fallback.getResource(PackType.CLIENT_RESOURCES, existingDef));
        assertNull(fallback.getResource(PackType.CLIENT_RESOURCES,
                Identifier.fromNamespaceAndPath("goety", "items/template_hammer.json")));
        assertNull(fallback.getResource(PackType.CLIENT_RESOURCES,
                Identifier.fromNamespaceAndPath("primity", "items/completely_missing.json")));
        assertNull(fallback.getResource(PackType.CLIENT_RESOURCES,
                Identifier.fromNamespaceAndPath("minecraft", "items/custom_test.json")));
        assertNull(fallback.getResource(PackType.SERVER_DATA,
                Identifier.fromNamespaceAndPath("create", "items/cogwheel.json")));

        assertEquals(
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"create:item/cogwheel\"}}",
                readUtf8(fallback.getResource(PackType.CLIENT_RESOURCES,
                        Identifier.fromNamespaceAndPath("create", "items/cogwheel.json"))));
        assertEquals(
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"goety:item/jei_dummy/none\"}}",
                readUtf8(fallback.getResource(PackType.CLIENT_RESOURCES,
                        Identifier.fromNamespaceAndPath("goety", "items/jei_dummy/none.json"))));
        assertEquals(
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"primity:block/loose_flint\"}}",
                readUtf8(fallback.getResource(PackType.CLIENT_RESOURCES,
                        Identifier.fromNamespaceAndPath("primity", "items/loose_flint.json"))));
        assertEquals(
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"primity:item/both\"}}",
                readUtf8(fallback.getResource(PackType.CLIENT_RESOURCES,
                        Identifier.fromNamespaceAndPath("primity", "items/both.json"))));

        // listResources respects path prefixes and ignores unrelated directories.
        Set<Identifier> listed = new HashSet<>();
        fallback.listResources(PackType.CLIENT_RESOURCES, "primity", "items", (id, s) -> listed.add(id));
        assertEquals(Set.of(
                Identifier.fromNamespaceAndPath("primity", "items/loose_flint.json"),
                Identifier.fromNamespaceAndPath("primity", "items/both.json")
        ), listed);
        Set<Identifier> wrongPrefix = new HashSet<>();
        fallback.listResources(PackType.CLIENT_RESOURCES, "primity", "items_extra", (id, s) -> wrongPrefix.add(id));
        assertTrue(wrongPrefix.isEmpty());

        fallback.close();
        assertFalse(closedBase.get());
    }

    @Test
    void multiPackResourceManagerGivesRealPackPrecedenceOverIndexZeroFallback() throws IOException {
        Identifier cogDef = Identifier.fromNamespaceAndPath("create", "items/cogwheel.json");
        Identifier cogModel = Identifier.fromNamespaceAndPath("create", "models/item/cogwheel.json");
        StubPack realPack = new StubPack("mod/create", Map.of(cogModel, "{}"), new AtomicBoolean());
        StubPack userOverride = new StubPack("file/user", Map.of(cogDef, "{\"custom\":true}"), new AtomicBoolean());

        FallbackItemDefinitionPack fallback = FallbackItemDefinitionPack.create(
                List.of(realPack), Set.of(Identifier.fromNamespaceAndPath("create", "cogwheel")));
        assertNotNull(fallback);

        try (MultiPackResourceManager manager = new MultiPackResourceManager(
                PackType.CLIENT_RESOURCES, List.of(fallback, realPack, userOverride))) {
            Resource res = manager.getResource(cogDef).orElseThrow();
            assertEquals("{\"custom\":true}", readUtf8(res::open));
            assertEquals(userOverride.packId(), res.sourcePackId());

            Map<Identifier, String> allListed = new HashMap<>();
            for (Map.Entry<Identifier, Resource> e : manager.listResources("items", id -> true).entrySet()) {
                allListed.put(e.getKey(), readUtf8(e.getValue()::open));
            }
            assertEquals("{\"custom\":true}", allListed.get(cogDef));
        }
    }

    @Test
    void returnsOriginalListWhenNothingNeedsSynthesis() {
        Identifier existingDef = Identifier.fromNamespaceAndPath("create", "items/wrench.json");
        List<PackResources> input = List.of(new StubPack("mod/create", Map.of(existingDef, "{}"), new AtomicBoolean()));
        assertSame(input, FallbackItemDefinitionPack.prependIfNeeded(
                input, Set.of(Identifier.fromNamespaceAndPath("create", "wrench"))));
        assertSame(input, FallbackItemDefinitionPack.prependIfNeeded(input, Set.of()));
    }

    private static String readUtf8(IoSupplier<InputStream> supplier) throws IOException {
        assertNotNull(supplier);
        try (InputStream in = supplier.get()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private record StubPack(String id, Map<Identifier, String> resources, AtomicBoolean closed) implements PackResources {
        @Override
        public IoSupplier<InputStream> getRootResource(String... elements) {
            return null;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
            if (type != PackType.CLIENT_RESOURCES) {
                return null;
            }
            String body = resources.get(location);
            return body == null ? null : () -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
            if (type != PackType.CLIENT_RESOURCES) {
                return;
            }
            String prefix = path.isEmpty() ? "" : (path.endsWith("/") ? path : path + "/");
            resources.forEach((resId, body) -> {
                if (resId.getNamespace().equals(namespace) && resId.getPath().startsWith(prefix)) {
                    output.accept(resId, () -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            if (type != PackType.CLIENT_RESOURCES) {
                return Set.of();
            }
            Set<String> namespaces = new HashSet<>();
            resources.keySet().forEach(resId -> namespaces.add(resId.getNamespace()));
            return namespaces;
        }

        @Override
        public <T> T getMetadataSection(MetadataSectionType<T> deserializer) {
            return null;
        }

        @Override
        public PackLocationInfo location() {
            return null;
        }

        @Override
        public String packId() {
            return id;
        }

        @Override
        public void close() {
            closed.set(true);
        }
    }
}
