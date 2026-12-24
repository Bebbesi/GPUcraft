package com.oalgocraft.gpucraft.gpu;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Zero-dependency reflective compatibility bridge enabling bit-exact CUDA {@code Climate$RTree}
 * biome acceleration alongside TerraBlender, Biolith, and Alex's Caves:
 * <ul>
 *   <li><b>Alex's Caves:</b> wraps {@code createResolverForChunk} at {@code @At("RETURN")}, so it
 *       automatically wraps our GPU resolver with zero special handling.</li>
 *   <li><b>TerraBlender:</b> checks 2D {@code getUniqueness(qx, 0, qz)} across the chunk's quart
 *       columns; when all columns lie in one region (~90%+ of chunks), dispatches that region's
 *       {@code Climate$RTree} on CUDA and falls back per-cell only for {@code DEFERRED_PLACEHOLDER}.</li>
 *   <li><b>Biolith:</b> non-Overworld/non-Nether dimensions run pure CUDA with zero Biolith work;
 *       Overworld/Nether run CUDA for the base RTree lookup, apply {@code getReplacementEntry}
 *       when {@code replacementRequests} matches, and fall back per-cell only when
 *       {@code subBiomeRequests} matches (preserving full {@code BiolithFittestNodes} parity).</li>
 * </ul>
 */
public final class BiomeCompatBridge {
    public record TreeSelection(
            Climate.ParameterList<Holder<Biome>> standardList,
            Object customRTree,
            boolean checkDeferredPlaceholder
    ) {}

    public static final class BiolithPlacementHandle {
        final Object placement;
        final Map<?, ?> replacementRequests;
        final Map<?, ?> subBiomeRequests;

        BiolithPlacementHandle(Object placement, Map<?, ?> replacementRequests, Map<?, ?> subBiomeRequests) {
            this.placement = placement;
            this.replacementRequests = replacementRequests;
            this.subBiomeRequests = subBiomeRequests;
        }

        public boolean hasAnyRules() {
            return (replacementRequests != null && !replacementRequests.isEmpty())
                    || (subBiomeRequests != null && !subBiomeRequests.isEmpty());
        }
    }

    // TerraBlender reflective handles
    private static final Class<?> TB_EXT_PARAM_LIST;
    private static final Method TB_IS_INITIALIZED;
    private static final Method TB_GET_UNIQUENESS;
    private static final Method TB_GET_TREE;
    private static final ResourceKey<Biome> TB_DEFERRED_PLACEHOLDER;

    // Biolith reflective handles
    private static final Class<?> BIOLITH_IFACE_SOURCE;
    private static final Method BIOLITH_GET_DIM_TYPE;
    private static final Method BIOLITH_GET_REPLACEMENT_ENTRY;
    private static final BiolithPlacementHandle BIOLITH_OVERWORLD;
    private static final BiolithPlacementHandle BIOLITH_NETHER;

    static {
        Class<?> tbCls = null;
        Method tbInit = null;
        Method tbUniq = null;
        Method tbTree = null;
        ResourceKey<Biome> tbDef = null;
        try {
            tbCls = Class.forName("terrablender.worldgen.IExtendedParameterList");
            tbInit = tbCls.getMethod("isInitialized");
            tbUniq = tbCls.getMethod("getUniqueness", int.class, int.class, int.class);
            tbTree = tbCls.getMethod("getTree", int.class);
            Class<?> regCls = Class.forName("terrablender.api.Region");
            @SuppressWarnings("unchecked")
            ResourceKey<Biome> def = (ResourceKey<Biome>) regCls.getField("DEFERRED_PLACEHOLDER").get(null);
            tbDef = def;
        } catch (Throwable ignored) {
            tbCls = null;
        }
        TB_EXT_PARAM_LIST = tbCls;
        TB_IS_INITIALIZED = tbInit;
        TB_GET_UNIQUENESS = tbUniq;
        TB_GET_TREE = tbTree;
        TB_DEFERRED_PLACEHOLDER = tbDef;

        Class<?> bioIface = null;
        Method bioGetDim = null;
        Method bioGetRepl = null;
        BiolithPlacementHandle bioOw = null;
        BiolithPlacementHandle bioNeth = null;
        try {
            bioIface = Class.forName("com.terraformersmc.biolith.impl.biome.InterfaceBiomeSource");
            bioGetDim = bioIface.getMethod("biolith$getDimensionType");
            Class<?> coordCls = Class.forName("com.terraformersmc.biolith.impl.biome.BiomeCoordinator");
            Class<?> placeCls = Class.forName("com.terraformersmc.biolith.impl.biome.DimensionBiomePlacement");
            bioGetRepl = placeCls.getMethod("getReplacementEntry", int.class, int.class, int.class, Holder.class);
            Field replF = placeCls.getDeclaredField("replacementRequests");
            replF.setAccessible(true);
            Field subF = placeCls.getDeclaredField("subBiomeRequests");
            subF.setAccessible(true);
            Object ow = coordCls.getField("OVERWORLD").get(null);
            Object neth = coordCls.getField("NETHER").get(null);
            if (ow != null) {
                bioOw = new BiolithPlacementHandle(ow, (Map<?, ?>) replF.get(ow), (Map<?, ?>) subF.get(ow));
            }
            if (neth != null) {
                bioNeth = new BiolithPlacementHandle(neth, (Map<?, ?>) replF.get(neth), (Map<?, ?>) subF.get(neth));
            }
        } catch (Throwable ignored) {
            bioIface = null;
        }
        BIOLITH_IFACE_SOURCE = bioIface;
        BIOLITH_GET_DIM_TYPE = bioGetDim;
        BIOLITH_GET_REPLACEMENT_ENTRY = bioGetRepl;
        BIOLITH_OVERWORLD = bioOw;
        BIOLITH_NETHER = bioNeth;
    }

    private BiomeCompatBridge() {}

    public static boolean isTerraBlenderPresent() {
        return TB_EXT_PARAM_LIST != null;
    }

    public static boolean isBiolithPresent() {
        return BIOLITH_IFACE_SOURCE != null;
    }

    /**
     * Resolves which {@code Climate$RTree} applies across the entire chunk volume.
     *
     * @return selection for CUDA dispatch, or {@code null} if the chunk straddles a TerraBlender region border.
     */
    public static TreeSelection resolveTreeForChunk(
            Climate.ParameterList<Holder<Biome>> params,
            int minQuartX, int minQuartZ,
            int sizeX, int sizeZ
    ) {
        if (params == null) {
            return null;
        }
        if (TB_EXT_PARAM_LIST != null && TB_EXT_PARAM_LIST.isInstance(params)) {
            try {
                boolean initialized = (boolean) TB_IS_INITIALIZED.invoke(params);
                if (initialized) {
                    int firstRegion = (int) TB_GET_UNIQUENESS.invoke(params, minQuartX, 0, minQuartZ);
                    for (int dx = 0; dx < sizeX; dx++) {
                        for (int dz = 0; dz < sizeZ; dz++) {
                            if (dx == 0 && dz == 0) continue;
                            int r = (int) TB_GET_UNIQUENESS.invoke(params, minQuartX + dx, 0, minQuartZ + dz);
                            if (r != firstRegion) {
                                return null; // Straddles region border -> clean CPU fallback
                            }
                        }
                    }
                    Object tree = TB_GET_TREE.invoke(params, firstRegion);
                    if (tree == null) {
                        return null;
                    }
                    return new TreeSelection(null, tree, firstRegion != 0);
                }
            } catch (Throwable ignored) {
                return null;
            }
        }
        if (params.getClass() != Climate.ParameterList.class) {
            return null;
        }
        return new TreeSelection(params, null, false);
    }

    public static boolean isDeferredPlaceholder(Holder<Biome> holder) {
        return TB_DEFERRED_PLACEHOLDER != null && holder != null && holder.is(TB_DEFERRED_PLACEHOLDER);
    }

    /**
     * Returns the active Biolith placement handle for Overworld/Nether, or {@code null} for
     * dimensions with no Biolith post-processing (all modded dimensions, End, etc.).
     */
    public static BiolithPlacementHandle resolveBiolithPlacement(MultiNoiseBiomeSource source) {
        if (BIOLITH_IFACE_SOURCE == null || source == null || !BIOLITH_IFACE_SOURCE.isInstance(source)) {
            return null;
        }
        try {
            @SuppressWarnings("unchecked")
            ResourceKey<DimensionType> dimKey = (ResourceKey<DimensionType>) BIOLITH_GET_DIM_TYPE.invoke(source);
            if (dimKey == null || dimKey.identifier() == null) {
                return null;
            }
            if (dimKey.identifier().equals(BuiltinDimensionTypes.OVERWORLD.identifier())) {
                return BIOLITH_OVERWORLD != null && BIOLITH_OVERWORLD.hasAnyRules() ? BIOLITH_OVERWORLD : null;
            }
            if (dimKey.identifier().equals(BuiltinDimensionTypes.NETHER.identifier())) {
                return BIOLITH_NETHER != null && BIOLITH_NETHER.hasAnyRules() ? BIOLITH_NETHER : null;
            }
            return null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Applies Biolith post-RTree replacement/sub-biome rules bit-exactly to a GPU-resolved biome.
     *
     * @return resolved biome, or {@code null} when {@code subBiomeRequests} requires full CPU
     *         {@code NoiseBiomeResolver} evaluation (ultimate + penultimate {@code BiolithFittestNodes}).
     */
    @SuppressWarnings("unchecked")
    public static Holder<Biome> applyBiolithOrNullForSubBiome(
            BiolithPlacementHandle handle,
            int qx, int qy, int qz,
            Holder<Biome> base
    ) {
        if (handle == null || base == null) {
            return base;
        }
        ResourceKey<Biome> baseKey = base.unwrapKey().orElse(null);
        Holder<Biome> current = base;
        if (baseKey != null && handle.replacementRequests != null && handle.replacementRequests.containsKey(baseKey)) {
            try {
                Holder<Biome> replaced = (Holder<Biome>) BIOLITH_GET_REPLACEMENT_ENTRY.invoke(
                        handle.placement, qx, qy, qz, base);
                if (replaced != null) {
                    current = replaced;
                }
            } catch (Throwable ignored) {
                return null;
            }
        }
        ResourceKey<Biome> curKey = current.unwrapKey().orElse(null);
        if (curKey != null && handle.subBiomeRequests != null && handle.subBiomeRequests.containsKey(curKey)) {
            // Sub-biome criteria can inspect BiolithFittestNodes (ultimate + penultimate) -> exact CPU fallback
            return null;
        }
        return current;
    }
}
