package com.techoptimizer.lod;

import com.techoptimizer.api.LodLevel;

/**
 * Detailed visual rendering capabilities permitted at each {@link LodLevel}.
 */
public record LodVisualProfile(
    LodLevel level,
    boolean renderModel,
    boolean renderPrimaryAnimations,
    boolean renderSecondaryAnimations,
    boolean renderDecorativeAnimations,
    boolean renderInternalOverlays,
    boolean renderParticles,
    boolean staticMinimalOnly
) {
    public static LodVisualProfile forLevel(LodLevel level) {
        return switch (level) {
            case LOD0 -> new LodVisualProfile(LodLevel.LOD0, true, true, true, true, true, true, false);
            case LOD1 -> new LodVisualProfile(LodLevel.LOD1, true, true, false, true, true, false, false);
            case LOD2 -> new LodVisualProfile(LodLevel.LOD2, true, true, false, false, false, false, false);
            case LOD3 -> new LodVisualProfile(LodLevel.LOD3, true, false, false, false, false, false, true);
            case SUSPENDED -> new LodVisualProfile(LodLevel.SUSPENDED, false, false, false, false, false, false, true);
        };
    }
}
