package com.techoptimizer;

import com.techoptimizer.api.IHudOverlay;
import com.techoptimizer.api.IMachineTracker;
import com.techoptimizer.api.IManagerRegistry;
import com.techoptimizer.api.IRenderOptimizer;
import com.techoptimizer.api.TechModAdapter;
import com.techoptimizer.config.ConfigManager;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entry point and manager registry for TechOptimizer.
 * Strictly client-side visual optimization; never modifies server ticks or simulation logic.
 */
@Mod(TechOptimizerCore.MOD_ID)
public final class TechOptimizerCore implements IManagerRegistry {
    public static final String MOD_ID = "techoptimizer";
    public static final Logger LOGGER = LoggerFactory.getLogger("TechOptimizer");

    private static volatile TechOptimizerCore instance;

    private final ConfigManager configManager;
    private final AtomicReference<IMachineTracker> machineTracker = new AtomicReference<>();
    private final AtomicReference<IRenderOptimizer> renderOptimizer = new AtomicReference<>();
    private final AtomicReference<IHudOverlay> hudOverlay = new AtomicReference<>();
    private final List<TechModAdapter> modAdapters = new CopyOnWriteArrayList<>();

    public TechOptimizerCore(IEventBus modEventBus, ModContainer modContainer, Dist dist) {
        instance = this;
        this.configManager = new ConfigManager();

        if (!dist.isClient()) {
            LOGGER.info("TechOptimizer loaded on dedicated server dist; visual subsystems disabled.");
            return;
        }

        modContainer.registerConfig(ModConfig.Type.CLIENT, configManager.getSpec());
        new TechOptimizerClient(this, modEventBus);
        modEventBus.addListener(this::onClientSetup);
        LOGGER.info("TechOptimizer core initialized on client dist.");
    }

    public static TechOptimizerCore getInstance() {
        TechOptimizerCore current = instance;
        if (current == null) {
            throw new IllegalStateException("TechOptimizerCore has not been constructed yet.");
        }
        return current;
    }

    public static Optional<IManagerRegistry> getRegistryIfPresent() {
        return Optional.ofNullable(instance);
    }

    public static @Nullable IManagerRegistry getRegistryOrNull() {
        return instance;
    }

    public static @Nullable IRenderOptimizer getActiveRenderOptimizer() {
        TechOptimizerCore current = instance;
        return current != null ? current.renderOptimizer.get() : null;
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        LOGGER.info(
            "TechOptimizer client setup complete (preset={}, adaptive={}, lod={}, occlusion={}, animationOpt={}).",
            configManager.getPreset(),
            configManager.isAdaptiveUpdatesEnabled(),
            configManager.isLodEnabled(),
            configManager.isOcclusionCullingEnabled(),
            configManager.isAnimationOptimizationEnabled()
        );
    }

    @Override
    public ConfigManager getConfigManager() {
        return configManager;
    }

    @Override
    public void setMachineTracker(IMachineTracker tracker) {
        machineTracker.set(tracker);
    }

    @Override
    public Optional<IMachineTracker> getMachineTracker() {
        return Optional.ofNullable(machineTracker.get());
    }

    @Override
    public void setRenderOptimizer(IRenderOptimizer optimizer) {
        renderOptimizer.set(optimizer);
    }

    @Override
    public Optional<IRenderOptimizer> getRenderOptimizer() {
        return Optional.ofNullable(renderOptimizer.get());
    }

    @Override
    public @Nullable IRenderOptimizer getRenderOptimizerOrNull() {
        return renderOptimizer.get();
    }

    @Override
    public void setHudOverlay(IHudOverlay overlay) {
        hudOverlay.set(overlay);
    }

    @Override
    public Optional<IHudOverlay> getHudOverlay() {
        return Optional.ofNullable(hudOverlay.get());
    }

    @Override
    public void registerModAdapter(TechModAdapter adapter) {
        if (adapter != null && adapter.isAvailable()) {
            modAdapters.add(adapter);
            LOGGER.info("Registered TechModAdapter for mod '{}'.", adapter.getModId());
        }
    }

    @Override
    public List<TechModAdapter> getModAdapters() {
        return Collections.unmodifiableList(modAdapters);
    }
}
