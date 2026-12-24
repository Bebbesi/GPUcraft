package com.oalgocraft.gpucraft.gpu;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Extracts MC 26.4 {@link Climate.RTree} into flat contiguous arrays suitable for single-DMA
 * persistent GPU registration and iterative stack DFS search.
 */
public final class BiomeTreeExtractor {
    public record FlatBiomeTree<T>(
            int nodeCount,
            int[] firstChild,
            int[] childCount,
            long[] paramMin7,
            long[] paramMax7,
            List<T> leaves
    ) {}

    private static final Field PARAM_LIST_INDEX_FIELD;
    private static final Field RTREE_ROOT_FIELD;
    private static final Field NODE_PARAM_SPACE_FIELD;
    private static final Field SUBTREE_CHILDREN_FIELD;
    private static final Field LEAF_VALUE_FIELD;
    private static final Class<?> SUBTREE_CLASS;
    private static final Class<?> LEAF_CLASS;
    private static final boolean READY;

    static {
        Field idxF = null;
        Field rootF = null;
        Field spaceF = null;
        Field childrenF = null;
        Field valueF = null;
        Class<?> subCls = null;
        Class<?> leafCls = null;
        try {
            idxF = findField(Climate.ParameterList.class, "index");
            Class<?> rtreeCls = Class.forName("net.minecraft.world.level.biome.Climate$RTree");
            rootF = findField(rtreeCls, "root");
            Class<?> nodeCls = Class.forName("net.minecraft.world.level.biome.Climate$RTree$Node");
            subCls = Class.forName("net.minecraft.world.level.biome.Climate$RTree$SubTree");
            leafCls = Class.forName("net.minecraft.world.level.biome.Climate$RTree$Leaf");
            spaceF = findField(nodeCls, "parameterSpace");
            childrenF = findField(subCls, "children");
            valueF = findField(leafCls, "value");
        } catch (ClassNotFoundException ignored) {
        }
        PARAM_LIST_INDEX_FIELD = idxF;
        RTREE_ROOT_FIELD = rootF;
        NODE_PARAM_SPACE_FIELD = spaceF;
        SUBTREE_CHILDREN_FIELD = childrenF;
        LEAF_VALUE_FIELD = valueF;
        SUBTREE_CLASS = subCls;
        LEAF_CLASS = leafCls;
        READY = idxF != null && rootF != null && spaceF != null && childrenF != null && valueF != null
                && subCls != null && leafCls != null;
    }

    private BiomeTreeExtractor() {}

    public static boolean isAvailable() {
        return READY;
    }

    @SuppressWarnings("unchecked")
    public static <T> Optional<FlatBiomeTree<T>> extract(Climate.ParameterList<T> parameterList) {
        if (!READY || parameterList == null) {
            return Optional.empty();
        }
        try {
            Object rtree = PARAM_LIST_INDEX_FIELD.get(parameterList);
            return extractTree(rtree);
        } catch (IllegalAccessException | RuntimeException ignored) {
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> Optional<FlatBiomeTree<T>> extractTree(Object rtree) {
        if (!READY || rtree == null) {
            return Optional.empty();
        }
        try {
            Object root = RTREE_ROOT_FIELD.get(rtree);
            if (root == null) return Optional.empty();

            // Breadth-first flattening so every SubTree's children occupy contiguous indices [firstChild .. firstChild + childCount)
            List<Object> bfsNodes = new ArrayList<>();
            List<Integer> firstChildren = new ArrayList<>();
            List<Integer> childCounts = new ArrayList<>();
            List<T> leaves = new ArrayList<>();

            bfsNodes.add(root);
            firstChildren.add(0);
            childCounts.add(0);

            for (int i = 0; i < bfsNodes.size(); i++) {
                Object node = bfsNodes.get(i);
                if (LEAF_CLASS.isInstance(node)) {
                    int leafIndex = leaves.size();
                    leaves.add((T) LEAF_VALUE_FIELD.get(node));
                    firstChildren.set(i, -(leafIndex + 1));
                    childCounts.set(i, 0);
                } else if (SUBTREE_CLASS.isInstance(node)) {
                    Object[] children = (Object[]) SUBTREE_CHILDREN_FIELD.get(node);
                    if (children == null) {
                        return Optional.empty();
                    }
                    int startIdx = bfsNodes.size();
                    firstChildren.set(i, startIdx);
                    childCounts.set(i, children.length);
                    for (Object child : children) {
                        bfsNodes.add(child);
                        firstChildren.add(0);
                        childCounts.add(0);
                    }
                } else {
                    return Optional.empty();
                }
            }

            int n = bfsNodes.size();
            int[] fc = new int[n];
            int[] cc = new int[n];
            long[] pMin = new long[n * 7];
            long[] pMax = new long[n * 7];

            for (int i = 0; i < n; i++) {
                fc[i] = firstChildren.get(i);
                cc[i] = childCounts.get(i);
                Climate.Parameter[] space = (Climate.Parameter[]) NODE_PARAM_SPACE_FIELD.get(bfsNodes.get(i));
                if (space == null || space.length != 7) {
                    return Optional.empty();
                }
                int base = i * 7;
                for (int a = 0; a < 7; a++) {
                    pMin[base + a] = space[a].min();
                    pMax[base + a] = space[a].max();
                }
            }

            return Optional.of(new FlatBiomeTree<>(n, fc, cc, pMin, pMax, List.copyOf(leaves)));
        } catch (IllegalAccessException | RuntimeException ignored) {
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    public static Optional<FlatBiomeTree<Holder<Biome>>> extractBiomes(Climate.ParameterList<Holder<Biome>> parameterList) {
        return extract(parameterList);
    }

    @SuppressWarnings("unchecked")
    public static Optional<FlatBiomeTree<Holder<Biome>>> extractBiomesFromTree(Object rtree) {
        return extractTree(rtree);
    }

    private static Field findField(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException | RuntimeException ignored) {
            return null;
        }
    }
}
