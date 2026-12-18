package com.oalgocraft.core.resources;

import com.oalgocraft.core.OalgoCraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.item.Item;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Lowest-precedence (index 0) virtual {@link PackResources} for {@link PackType#CLIENT_RESOURCES}
 * that synthesizes missing MC 26.4 {@code assets/<ns>/items/<id>.json} client item definitions
 * for registered modded items whose legacy {@code models/item/<id>.json} (or, as fallback,
 * {@code models/block/<id>.json}) exists in the active packs.
 *
 * <p>Because it is prepended at index 0 of {@code MultiPackResourceManager} AND explicitly skips
 * any {@code items/<id>.json} already supplied by an active pack, real vanilla/mod/KubeJS/user
 * resource packs always take precedence.
 */
public final class FallbackItemDefinitionPack implements PackResources {
    public static final String PACK_ID = "oalgocraft:fallback_item_definitions";

    private static final String ITEMS_PREFIX = "items/";
    private static final String ITEM_MODELS_PREFIX = "models/item/";
    private static final String BLOCK_MODELS_PREFIX = "models/block/";
    private static final String JSON_SUFFIX = ".json";

    private static final PackLocationInfo LOCATION = new PackLocationInfo(
            PACK_ID,
            Component.literal("OalgoCraft Fallback Item Definitions"),
            PackSource.BUILT_IN,
            Optional.empty()
    );

    private final Map<String, Map<Identifier, byte[]>> byNamespace;
    private final Set<String> namespaces;
    private final int totalEntries;

    private FallbackItemDefinitionPack(Map<String, Map<Identifier, byte[]>> byNamespace, int totalEntries) {
        this.byNamespace = byNamespace;
        this.namespaces = Collections.unmodifiableSet(byNamespace.keySet());
        this.totalEntries = totalEntries;
    }

    public static List<PackResources> prependIfNeeded(List<PackResources> packs) {
        if (packs == null || packs.isEmpty()) {
            return packs;
        }
        return prependIfNeeded(packs, collectRequestedItemModels());
    }

    static List<PackResources> prependIfNeeded(List<PackResources> packs, Set<Identifier> requestedItemModels) {
        if (packs == null || packs.isEmpty() || requestedItemModels == null || requestedItemModels.isEmpty()) {
            return packs;
        }
        for (PackResources pack : packs) {
            if (pack instanceof FallbackItemDefinitionPack) {
                return packs;
            }
        }
        FallbackItemDefinitionPack fallback = create(packs, requestedItemModels);
        if (fallback == null) {
            return packs;
        }
        OalgoCraft.LOG.info(
                "[oalgocraft] Synthesized {} fallback MC 26.4 item definitions across {} namespaces",
                fallback.totalEntries,
                fallback.namespaces.size()
        );
        List<PackResources> result = new ArrayList<>(packs.size() + 1);
        result.add(fallback);
        result.addAll(packs);
        return result;
    }

    static FallbackItemDefinitionPack create(List<PackResources> packs, Set<Identifier> requestedItemModels) {
        Map<String, Set<String>> remainingByNs = new HashMap<>();
        for (Identifier id : requestedItemModels) {
            if (id == null || "minecraft".equals(id.getNamespace())) {
                continue;
            }
            remainingByNs.computeIfAbsent(id.getNamespace(), k -> new HashSet<>()).add(id.getPath());
        }
        if (remainingByNs.isEmpty()) {
            return null;
        }

        // Cache active packs' relevant namespaces once to avoid repeated queries across both passes.
        Map<String, List<PackResources>> packsByNs = new HashMap<>();
        for (PackResources pack : packs) {
            if (pack == null || pack instanceof FallbackItemDefinitionPack) {
                continue;
            }
            Set<String> packNamespaces = pack.getNamespaces(PackType.CLIENT_RESOURCES);
            if (packNamespaces == null || packNamespaces.isEmpty()) {
                continue;
            }
            for (String ns : packNamespaces) {
                if (remainingByNs.containsKey(ns)) {
                    packsByNs.computeIfAbsent(ns, k -> new ArrayList<>()).add(pack);
                }
            }
        }
        if (packsByNs.isEmpty()) {
            return null;
        }

        Map<String, Map<Identifier, byte[]>> synthesized = new HashMap<>();
        int count = 0;

        for (Map.Entry<String, List<PackResources>> entry : packsByNs.entrySet()) {
            String ns = entry.getKey();
            List<PackResources> nsPacks = entry.getValue();
            Set<String> remaining = remainingByNs.get(ns);
            if (remaining == null || remaining.isEmpty()) {
                continue;
            }

            // Pass 1: drop IDs that already have an explicit assets/<ns>/items/<id>.json.
            for (PackResources pack : nsPacks) {
                if (remaining.isEmpty()) {
                    break;
                }
                pack.listResources(PackType.CLIENT_RESOURCES, ns, "items", (resId, supplier) -> {
                    String modelId = extractId(resId, ITEMS_PREFIX);
                    if (modelId != null) {
                        remaining.remove(modelId);
                    }
                });
            }
            if (remaining.isEmpty()) {
                continue;
            }

            // Pass 2: match models/item/<id>.json first; track models/block/<id>.json as fallback.
            Map<Identifier, byte[]> nsOut = new HashMap<>();
            Set<String> blockCandidates = null;
            for (PackResources pack : nsPacks) {
                if (remaining.isEmpty()) {
                    break;
                }
                pack.listResources(PackType.CLIENT_RESOURCES, ns, "models/item", (resId, supplier) -> {
                    String modelId = extractId(resId, ITEM_MODELS_PREFIX);
                    if (modelId != null && remaining.remove(modelId)) {
                        putDefinition(nsOut, ns, modelId, "item");
                    }
                });
                if (!remaining.isEmpty()) {
                    Set<String> foundBlocks = blockCandidates;
                    List<String> added = new ArrayList<>();
                    pack.listResources(PackType.CLIENT_RESOURCES, ns, "models/block", (resId, supplier) -> {
                        String modelId = extractId(resId, BLOCK_MODELS_PREFIX);
                        if (modelId != null && remaining.contains(modelId)
                                && (foundBlocks == null || !foundBlocks.contains(modelId))) {
                            added.add(modelId);
                        }
                    });
                    if (!added.isEmpty()) {
                        if (blockCandidates == null) {
                            blockCandidates = new HashSet<>();
                        }
                        blockCandidates.addAll(added);
                    }
                }
            }
            if (blockCandidates != null) {
                for (String modelId : blockCandidates) {
                    if (remaining.remove(modelId)) {
                        putDefinition(nsOut, ns, modelId, "block");
                    }
                }
            }
            if (!nsOut.isEmpty()) {
                synthesized.put(ns, Collections.unmodifiableMap(nsOut));
                count += nsOut.size();
            }
        }

        return count == 0 ? null : new FallbackItemDefinitionPack(Collections.unmodifiableMap(synthesized), count);
    }

    private static String extractId(Identifier resId, String prefix) {
        if (resId == null) {
            return null;
        }
        String path = resId.getPath();
        if (path.length() <= prefix.length() + JSON_SUFFIX.length()
                || !path.startsWith(prefix)
                || !path.endsWith(JSON_SUFFIX)) {
            return null;
        }
        return path.substring(prefix.length(), path.length() - JSON_SUFFIX.length());
    }

    private static void putDefinition(Map<Identifier, byte[]> nsOut, String ns, String modelId, String modelKind) {
        Identifier defId = Identifier.fromNamespaceAndPath(ns, ITEMS_PREFIX + modelId + JSON_SUFFIX);
        String json = "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + ns + ":" + modelKind + "/" + modelId + "\"}}";
        nsOut.put(defId, json.getBytes(StandardCharsets.UTF_8));
    }

    private static Set<Identifier> collectRequestedItemModels() {
        Set<Identifier> requested = new HashSet<>();
        try {
            for (Item item : BuiltInRegistries.ITEM) {
                Identifier modelId = null;
                try {
                    modelId = item.components().get(DataComponents.ITEM_MODEL);
                } catch (RuntimeException ignored) {
                    // Holder.Reference.components() throws NullPointerException before registry finalization.
                }
                if (modelId == null) {
                    modelId = BuiltInRegistries.ITEM.getKey(item);
                }
                if (modelId != null && !"minecraft".equals(modelId.getNamespace())) {
                    requested.add(modelId);
                }
            }
        } catch (Throwable ignored) {
            return Set.of();
        }
        return requested;
    }

    int synthesizedCount() {
        return totalEntries;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        return null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
        if (type != PackType.CLIENT_RESOURCES || location == null) {
            return null;
        }
        Map<Identifier, byte[]> nsMap = byNamespace.get(location.getNamespace());
        if (nsMap == null) {
            return null;
        }
        byte[] bytes = nsMap.get(location);
        return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput resourceOutput) {
        if (type != PackType.CLIENT_RESOURCES || namespace == null || path == null || resourceOutput == null) {
            return;
        }
        if (!path.isEmpty() && !"items".equals(path) && !path.startsWith(ITEMS_PREFIX)) {
            return;
        }
        Map<Identifier, byte[]> nsMap = byNamespace.get(namespace);
        if (nsMap == null) {
            return;
        }
        String prefix = path.isEmpty() ? "" : (path.endsWith("/") ? path : path + "/");
        for (Map.Entry<Identifier, byte[]> entry : nsMap.entrySet()) {
            if (entry.getKey().getPath().startsWith(prefix)) {
                byte[] bytes = entry.getValue();
                resourceOutput.accept(entry.getKey(), () -> new ByteArrayInputStream(bytes));
            }
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? namespaces : Set.of();
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionType<T> deserializer) {
        return null;
    }

    @Override
    public PackLocationInfo location() {
        return LOCATION;
    }

    @Override
    public boolean isHidden() {
        return true;
    }

    @Override
    public void close() {
        // Virtual in-memory pack; never closes the underlying real packs.
    }
}
