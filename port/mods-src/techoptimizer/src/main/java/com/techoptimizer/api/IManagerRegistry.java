package com.techoptimizer.api;

import com.techoptimizer.config.ConfigManager;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Central registry exposing TechOptimizer's configuration, subsystem managers, and mod adapters.
 */
public interface IManagerRegistry {
    ConfigManager getConfigManager();

    void setMachineTracker(IMachineTracker tracker);

    Optional<IMachineTracker> getMachineTracker();

    void setRenderOptimizer(IRenderOptimizer optimizer);

    Optional<IRenderOptimizer> getRenderOptimizer();

    default @Nullable IRenderOptimizer getRenderOptimizerOrNull() {
        return getRenderOptimizer().orElse(null);
    }

    void setHudOverlay(IHudOverlay hudOverlay);

    Optional<IHudOverlay> getHudOverlay();

    void registerModAdapter(TechModAdapter adapter);

    List<TechModAdapter> getModAdapters();
}
