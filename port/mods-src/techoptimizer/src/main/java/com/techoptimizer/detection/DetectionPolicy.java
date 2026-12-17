package com.techoptimizer.detection;

import com.techoptimizer.config.ConfigManager;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Policy abstraction for detection filtering and custom BER presence checks.
 * Decouples {@link ModDetectionManager} from NeoForge config/client singletons during unit tests.
 */
public interface DetectionPolicy {
    boolean isWhitelisted(String blockEntityId);

    boolean isBlacklisted(String blockEntityId);

    boolean isModExcluded(String modId);

    boolean hasCustomRenderer(BlockEntityType<?> type);

    static DetectionPolicy fromConfig(ConfigManager configManager) {
        return new DetectionPolicy() {
            @Override
            public boolean isWhitelisted(String blockEntityId) {
                return safeQuery(() -> configManager.isWhitelisted(blockEntityId));
            }

            @Override
            public boolean isBlacklisted(String blockEntityId) {
                return safeQuery(() -> configManager.isBlacklisted(blockEntityId));
            }

            @Override
            public boolean isModExcluded(String modId) {
                return safeQuery(() -> configManager.isModExcluded(modId));
            }

            @Override
            public boolean hasCustomRenderer(BlockEntityType<?> type) {
                return ModDetectionManager.checkClientCustomRenderer(type);
            }
        };
    }

    private static boolean safeQuery(java.util.function.BooleanSupplier supplier) {
        try {
            return supplier.getAsBoolean();
        } catch (IllegalStateException ignored) {
            // Config spec not yet bound to a loaded ModConfig file.
            return false;
        }
    }
}
