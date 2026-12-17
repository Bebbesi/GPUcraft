package com.techoptimizer.update;

import com.techoptimizer.api.LodLevel;
import com.techoptimizer.api.OptimizationPreset;
import com.techoptimizer.config.ConfigManager;

/**
 * Configuration view for {@link AdaptiveUpdateManager}.
 */
public interface AdaptiveUpdateSettings {
    boolean isAdaptiveUpdatesEnabled();

    OptimizationPreset getPreset();

    int getIntervalTicks(LodLevel level);

    static AdaptiveUpdateSettings fromConfig(ConfigManager configManager) {
        return new AdaptiveUpdateSettings() {
            @Override
            public boolean isAdaptiveUpdatesEnabled() {
                try {
                    return configManager.isAdaptiveUpdatesEnabled();
                } catch (IllegalStateException ignored) {
                    return true;
                }
            }

            @Override
            public OptimizationPreset getPreset() {
                try {
                    return configManager.getPreset();
                } catch (IllegalStateException ignored) {
                    return OptimizationPreset.BALANCED;
                }
            }

            @Override
            public int getIntervalTicks(LodLevel level) {
                try {
                    return configManager.getEffectiveIntervalTicks(level);
                } catch (IllegalStateException ignored) {
                    return defaultInterval(level, getPreset());
                }
            }
        };
    }

    static AdaptiveUpdateSettings forPreset(OptimizationPreset preset, boolean enabled) {
        return new AdaptiveUpdateSettings() {
            @Override
            public boolean isAdaptiveUpdatesEnabled() {
                return enabled;
            }

            @Override
            public OptimizationPreset getPreset() {
                return preset;
            }

            @Override
            public int getIntervalTicks(LodLevel level) {
                return defaultInterval(level, preset);
            }
        };
    }

    static AdaptiveUpdateSettings custom(
        boolean enabled,
        OptimizationPreset preset,
        int lod0Interval,
        int lod1Interval,
        int lod2Interval,
        int lod3Interval,
        int suspendedInterval
    ) {
        return new AdaptiveUpdateSettings() {
            @Override
            public boolean isAdaptiveUpdatesEnabled() {
                return enabled;
            }

            @Override
            public OptimizationPreset getPreset() {
                return preset;
            }

            @Override
            public int getIntervalTicks(LodLevel level) {
                int base = switch (level) {
                    case LOD0 -> lod0Interval;
                    case LOD1 -> lod1Interval;
                    case LOD2 -> lod2Interval;
                    case LOD3 -> lod3Interval;
                    case SUSPENDED -> suspendedInterval;
                };
                return Math.max(1, (int) Math.round(base * preset.getIntervalScale()));
            }
        };
    }

    static int defaultInterval(LodLevel level, OptimizationPreset preset) {
        int base = switch (level) {
            case LOD0 -> 1;
            case LOD1 -> 2;
            case LOD2 -> 4;
            case LOD3 -> 8;
            case SUSPENDED -> 40;
        };
        return Math.max(1, (int) Math.round(base * preset.getIntervalScale()));
    }
}
