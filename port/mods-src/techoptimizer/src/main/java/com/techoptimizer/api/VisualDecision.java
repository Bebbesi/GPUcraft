package com.techoptimizer.api;

/**
 * Client-side visual rendering decision for a BlockEntity in the current frame/tick.
 */
public record VisualDecision(
    LodLevel lodLevel,
    boolean shouldExtractAndSubmit,
    boolean shouldAnimate,
    boolean shouldSpawnParticles,
    int effectiveIntervalTicks,
    String reason
) {
    public static final VisualDecision FULL = new VisualDecision(
        LodLevel.LOD0,
        true,
        true,
        true,
        1,
        "full_detail"
    );

    public static VisualDecision culled(LodLevel level, String reason) {
        return new VisualDecision(level, false, false, false, level.getDefaultIntervalTicks(), reason);
    }
}
