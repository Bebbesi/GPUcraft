package com.techoptimizer.lod;

import com.techoptimizer.api.LodLevel;
import com.techoptimizer.api.OptimizationPreset;
import com.techoptimizer.config.ConfigManager;

/**
 * Configuration view for {@link LODManager}, allowing direct construction in unit tests
 * and live delegation to {@link ConfigManager} in production.
 */
public interface LodSettings {
    boolean isLodEnabled();

    double getMaxDistance(LodLevel level);

    double getHysteresisMargin();

    static LodSettings fromConfig(ConfigManager configManager, double hysteresisMargin) {
        return new LodSettings() {
            @Override
            public boolean isLodEnabled() {
                try {
                    return configManager.isLodEnabled();
                } catch (IllegalStateException ignored) {
                    return true;
                }
            }

            @Override
            public double getMaxDistance(LodLevel level) {
                try {
                    return configManager.getEffectiveDistance(level);
                } catch (IllegalStateException ignored) {
                    return defaultDistance(level, OptimizationPreset.BALANCED);
                }
            }

            @Override
            public double getHysteresisMargin() {
                return hysteresisMargin;
            }
        };
    }

    static LodSettings fixed(
        boolean enabled,
        double lod0Dist,
        double lod1Dist,
        double lod2Dist,
        double lod3Dist,
        double hysteresisMargin
    ) {
        return new LodSettings() {
            @Override
            public boolean isLodEnabled() {
                return enabled;
            }

            @Override
            public double getMaxDistance(LodLevel level) {
                return switch (level) {
                    case LOD0 -> lod0Dist;
                    case LOD1 -> lod1Dist;
                    case LOD2 -> lod2Dist;
                    case LOD3 -> lod3Dist;
                    case SUSPENDED -> Double.MAX_VALUE;
                };
            }

            @Override
            public double getHysteresisMargin() {
                return hysteresisMargin;
            }
        };
    }

    static double defaultDistance(LodLevel level, OptimizationPreset preset) {
        double scale = preset.getDistanceScale();
        return switch (level) {
            case LOD0 -> 16.0 * scale;
            case LOD1 -> 32.0 * scale;
            case LOD2 -> 64.0 * scale;
            case LOD3 -> 128.0 * scale;
            case SUSPENDED -> Double.MAX_VALUE;
        };
    }
}
