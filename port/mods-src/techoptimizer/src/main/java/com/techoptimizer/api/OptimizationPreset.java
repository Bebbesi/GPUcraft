package com.techoptimizer.api;

/**
 * High-level optimization preset profiles balancing visual fidelity against frame time.
 */
public enum OptimizationPreset {
    PERFORMANCE(0.65, 2.0, true, true),
    BALANCED(1.0, 1.0, true, true),
    QUALITY(1.5, 0.5, true, false);

    private final double distanceScale;
    private final double intervalScale;
    private final boolean aggressiveCulling;
    private final boolean throttleParticles;

    OptimizationPreset(
        double distanceScale,
        double intervalScale,
        boolean aggressiveCulling,
        boolean throttleParticles
    ) {
        this.distanceScale = distanceScale;
        this.intervalScale = intervalScale;
        this.aggressiveCulling = aggressiveCulling;
        this.throttleParticles = throttleParticles;
    }

    public double getDistanceScale() {
        return distanceScale;
    }

    public double getIntervalScale() {
        return intervalScale;
    }

    public boolean isAggressiveCulling() {
        return aggressiveCulling;
    }

    public boolean isThrottleParticles() {
        return throttleParticles;
    }
}
