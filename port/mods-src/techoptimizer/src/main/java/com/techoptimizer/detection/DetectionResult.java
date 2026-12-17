package com.techoptimizer.detection;

import com.techoptimizer.api.TechMachineCategory;

/**
 * Cached classification result for a {@link net.minecraft.world.level.block.entity.BlockEntityType}.
 * Computed once per type and reused on every frame with zero per-frame reflection.
 */
public record DetectionResult(
    String blockEntityId,
    String modId,
    boolean techMachine,
    TechMachineCategory category,
    boolean hasCustomRenderer,
    boolean whitelisted,
    boolean blacklisted,
    boolean modExcluded,
    String adapterId,
    String reason
) {
    public static DetectionResult excluded(String blockEntityId, String modId) {
        return new DetectionResult(
            blockEntityId,
            modId,
            false,
            TechMachineCategory.OTHER,
            false,
            false,
            false,
            true,
            "excluded",
            "mod_excluded"
        );
    }

    public boolean shouldTrack() {
        if (modExcluded) {
            return false;
        }
        return techMachine || whitelisted || blacklisted;
    }
}
