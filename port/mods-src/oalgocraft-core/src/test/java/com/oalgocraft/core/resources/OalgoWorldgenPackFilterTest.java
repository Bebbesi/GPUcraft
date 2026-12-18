package com.oalgocraft.core.resources;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OalgoWorldgenPackFilterTest {
    private static final Set<String> TEST_LOADED_MODS = Set.of("oalgocraft", "create", "createdeco", "malum");
    private static final Predicate<String> MOD_LOADED = TEST_LOADED_MODS::contains;

    @Test
    void shadowsOnlyOalgoCraftWorldgenAndDimensionPaths() {
        assertTrue(OalgoWorldgenPackFilter.isShadowedWorldgenPath("oalgocraft", "dimension_type/age07.json"));
        assertTrue(OalgoWorldgenPackFilter.isShadowedWorldgenPath("oalgocraft", "dimension/age07.json"));
        assertTrue(OalgoWorldgenPackFilter.isShadowedWorldgenPath("oalgocraft", "worldgen/biome/age07_wastes.json"));
        assertTrue(OalgoWorldgenPackFilter.isShadowedWorldgenPath("oalgocraft", "worldgen/noise_settings/age07.json"));

        assertFalse(OalgoWorldgenPackFilter.isShadowedWorldgenPath("oalgocraft", "recipe/iron_gear.json"));
        assertFalse(OalgoWorldgenPackFilter.isShadowedWorldgenPath("oalgocraft", "tags/item/ingots.json"));
        assertFalse(OalgoWorldgenPackFilter.isShadowedWorldgenPath("minecraft", "worldgen/biome/plains.json"));
        assertFalse(OalgoWorldgenPackFilter.isShadowedWorldgenPath("nullscape", "worldgen/density_function/base.json"));
    }

    @Test
    void detectsSearchRootsAndKubePackIdentities() {
        assertTrue(OalgoWorldgenPackFilter.mayContainShadowedPath("oalgocraft", ""));
        assertTrue(OalgoWorldgenPackFilter.mayContainShadowedPath("oalgocraft", "worldgen"));
        assertTrue(OalgoWorldgenPackFilter.mayContainShadowedPath("oalgocraft", "worldgen/biome"));
        assertTrue(OalgoWorldgenPackFilter.mayContainShadowedPath("oalgocraft", "dimension_type"));
        assertFalse(OalgoWorldgenPackFilter.mayContainShadowedPath("oalgocraft", "recipe"));
        assertFalse(OalgoWorldgenPackFilter.mayContainShadowedPath("minecraft", "worldgen"));

        assertTrue(OalgoWorldgenPackFilter.isKubePackIdentity(
                "dev.latvian.mods.kubejs.script.data.KubeFileResourcePack", "mod/kubejs"));
        assertTrue(OalgoWorldgenPackFilter.isKubePackIdentity(
                "java.lang.Object", "KubeJS File Resource Pack [data]"));
        assertFalse(OalgoWorldgenPackFilter.isKubePackIdentity(
                "net.neoforged.neoforge.resource.PathPackResources", "mod/oalgocraft"));
    }

    @Test
    void filtersLegacyKubeJsOverridesWhileKeepingValidBridgesAndRecipes() {
        Identifier coreMarker = Identifier.fromNamespaceAndPath("oalgocraft", "dimension_type/age07.json");
        Identifier bridgeRecipe = Identifier.fromNamespaceAndPath("oalgocraft", "recipe/bridge/mixing/test.json");
        Identifier spelunkeryLoot = Identifier.fromNamespaceAndPath("spelunkery", "loot_table/blocks/granite_zinc_ore.json");
        Identifier hexereiLoot = Identifier.fromNamespaceAndPath("hexerei", "loot_table/blocks/willow_vines.json");
        Identifier chemicaRecipe = Identifier.fromNamespaceAndPath("chemica", "recipe/mixing/caustic_soda.json");
        Identifier createLegacyCrushing = Identifier.fromNamespaceAndPath("create", "recipe/crushing/asurine.json");
        Identifier createLegacyCopper = Identifier.fromNamespaceAndPath("create", "recipe/crushing/copper_ore.json");
        Identifier createValidCustom = Identifier.fromNamespaceAndPath("create", "recipe/crushing/valid_custom.json");
        Identifier createdecoLegacyPlacard = Identifier.fromNamespaceAndPath("createdeco", "recipe/placard.json");
        Identifier createdecoValid264 = Identifier.fromNamespaceAndPath("createdeco", "recipe/valid_sign.json");
        Identifier malumValid = Identifier.fromNamespaceAndPath("malum", "recipe/create/milling/grim_talc.json");

        PackResources corePack = new StubPack("mod/oalgocraft", Map.of(coreMarker, "{}"));
        PackResources kubePack = new StubPack("KubeJS File Resource Pack [data]", Map.ofEntries(
                Map.entry(coreMarker, "{\"legacy\":true}"),
                Map.entry(bridgeRecipe, "{\"type\":\"create:mixing\"}"),
                Map.entry(spelunkeryLoot, "{\"type\":\"minecraft:block\"}"),
                Map.entry(hexereiLoot, "{\"type\":\"minecraft:block\"}"),
                Map.entry(chemicaRecipe, "{\"type\":\"create:mixing\"}"),
                Map.entry(createLegacyCrushing, "{\"results\":[{\"id\":\"spelunkery:raw_zinc_nugget\"}]}"),
                Map.entry(createLegacyCopper, "{\"results\":[{\"id\":\"chemica:arsenic_dust\"}]}"),
                Map.entry(createValidCustom, "{\"results\":[{\"id\":\"minecraft:iron_nugget\"}]}"),
                Map.entry(createdecoLegacyPlacard, "{\"ingredients\":[{\"tag\":\"createdeco:placards\"},{\"item\":\"minecraft:white_dye\"}]}"),
                Map.entry(createdecoValid264, "{\"ingredients\":[\"#createdeco:placards\",\"minecraft:white_dye\"]}"),
                Map.entry(malumValid, "{\"type\":\"create:milling\",\"results\":[{\"count\":6,\"id\":\"minecraft:bone_meal\"}]}")
        ));

        List<PackResources> filtered = OalgoWorldgenPackFilter.filterKubeJsPacks(
                PackType.SERVER_DATA, List.of(corePack, kubePack), MOD_LOADED);
        assertSame(corePack, filtered.get(0));
        PackResources wrappedKube = filtered.get(1);

        assertNull(wrappedKube.getResource(PackType.SERVER_DATA, coreMarker));
        assertNull(wrappedKube.getResource(PackType.SERVER_DATA, spelunkeryLoot));
        assertNull(wrappedKube.getResource(PackType.SERVER_DATA, hexereiLoot));
        assertNull(wrappedKube.getResource(PackType.SERVER_DATA, chemicaRecipe));
        assertNull(wrappedKube.getResource(PackType.SERVER_DATA, createLegacyCrushing));
        assertNull(wrappedKube.getResource(PackType.SERVER_DATA, createLegacyCopper));
        assertNull(wrappedKube.getResource(PackType.SERVER_DATA, createdecoLegacyPlacard));

        assertNotNull(wrappedKube.getResource(PackType.SERVER_DATA, bridgeRecipe));
        assertNotNull(wrappedKube.getResource(PackType.SERVER_DATA, createValidCustom));
        assertNotNull(wrappedKube.getResource(PackType.SERVER_DATA, createdecoValid264));
        assertNotNull(wrappedKube.getResource(PackType.SERVER_DATA, malumValid));

        Set<Identifier> createListed = new HashSet<>();
        wrappedKube.listResources(PackType.SERVER_DATA, "create", "recipe", (id, s) -> createListed.add(id));
        assertEquals(Set.of(createValidCustom), createListed);

        Set<Identifier> spelunkeryListed = new HashSet<>();
        wrappedKube.listResources(PackType.SERVER_DATA, "spelunkery", "", (id, s) -> spelunkeryListed.add(id));
        assertTrue(spelunkeryListed.isEmpty());
    }

    @Test
    void filtersMissingLegendaryMonstersClientSoundsJsonOnlyWhenUnloaded() {
        Identifier lmSounds = Identifier.fromNamespaceAndPath("legendary_monsters", "sounds.json");
        Identifier lmOther = Identifier.fromNamespaceAndPath("legendary_monsters", "lang/en_us.json");
        Identifier otherSounds = Identifier.fromNamespaceAndPath("oalgocraft", "sounds.json");

        PackResources kubeAssets = new StubPack("KubeJS File Resource Pack [assets]", Map.of(
                lmSounds, "{}",
                lmOther, "{}",
                otherSounds, "{}"
        ));
        PackResources modPack = new StubPack("mod/oalgocraft", Map.of(otherSounds, "{}"));

        List<PackResources> unloaded = OalgoWorldgenPackFilter.filterKubeJsPacks(
                PackType.CLIENT_RESOURCES, List.of(modPack, kubeAssets), MOD_LOADED);
        assertSame(modPack, unloaded.get(0));
        PackResources wrapped = unloaded.get(1);
        assertNull(wrapped.getResource(PackType.CLIENT_RESOURCES, lmSounds));
        assertNotNull(wrapped.getResource(PackType.CLIENT_RESOURCES, lmOther));
        assertNotNull(wrapped.getResource(PackType.CLIENT_RESOURCES, otherSounds));

        Set<Identifier> listed = new HashSet<>();
        wrapped.listResources(PackType.CLIENT_RESOURCES, "legendary_monsters", "", (id, s) -> listed.add(id));
        assertEquals(Set.of(lmOther), listed);

        List<PackResources> input = List.of(modPack, kubeAssets);
        assertSame(input, OalgoWorldgenPackFilter.filterKubeJsPacks(
                PackType.CLIENT_RESOURCES, input, id -> "legendary_monsters".equals(id)));
    }

    private record StubPack(String id, Map<Identifier, String> resources) implements PackResources {
        @Override
        public IoSupplier<InputStream> getRootResource(String... elements) {
            return null;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
            String body = resources.get(location);
            return body == null ? null : () -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
            String prefix = path.isEmpty() ? "" : (path.endsWith("/") ? path : path + "/");
            resources.forEach((id, body) -> {
                if (id.getNamespace().equals(namespace) && id.getPath().startsWith(prefix)) {
                    output.accept(id, () -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            Set<String> namespaces = new HashSet<>();
            resources.keySet().forEach(id -> namespaces.add(id.getNamespace()));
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
        }
    }
}
