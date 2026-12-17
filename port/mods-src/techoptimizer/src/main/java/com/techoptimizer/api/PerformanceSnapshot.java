package com.techoptimizer.api;

/**
 * Snapshot of client-side visual optimization metrics for HUD and command reporting.
 */
public record PerformanceSnapshot(
    double averageFrameTimeMs,
    double estimatedFps,
    int totalTrackedMachines,
    int renderedMachines,
    int culledMachines,
    int throttledMachines,
    int suspendedMachines,
    int particlesSuppressed,
    int activeAnimations,
    OptimizationPreset activePreset
) {
    public static final PerformanceSnapshot EMPTY = new PerformanceSnapshot(
        0.0,
        0.0,
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        OptimizationPreset.BALANCED
    );
}
