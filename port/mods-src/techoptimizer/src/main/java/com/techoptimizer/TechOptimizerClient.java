package com.techoptimizer;

import com.techoptimizer.animation.AnimationManager;
import com.techoptimizer.api.IManagerRegistry;
import com.techoptimizer.api.IRenderOptimizer;
import com.techoptimizer.api.LodLevel;
import com.techoptimizer.api.PerformanceSnapshot;
import com.techoptimizer.api.TechModAdapter;
import com.techoptimizer.api.TrackedMachineState;
import com.techoptimizer.api.VisualDecision;
import com.techoptimizer.command.TechOptimizerCommand;
import com.techoptimizer.compat.RenderingCompatibility;
import com.techoptimizer.config.ConfigManager;
import com.techoptimizer.culling.OcclusionCullingManager;
import com.techoptimizer.detection.DetectionResult;
import com.techoptimizer.detection.ModDetectionManager;
import com.techoptimizer.lod.LODManager;
import com.techoptimizer.perf.PerformanceMonitor;
import com.techoptimizer.tracking.BlockEntityTracker;
import com.techoptimizer.ui.DebugOverlay;
import com.techoptimizer.update.AdaptiveUpdateManager;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jspecify.annotations.Nullable;

/**
 * Client-side orchestrator that wires all 11 TechOptimizer subsystems together,
 * implements {@link IRenderOptimizer} for the client mixins, and handles tick/lifecycle events.
 */
public final class TechOptimizerClient implements IRenderOptimizer {
    private final IManagerRegistry registry;
    private final ConfigManager configManager;
    private final ModDetectionManager modDetectionManager;
    private final LODManager lodManager;
    private final AdaptiveUpdateManager adaptiveUpdateManager;
    private final BlockEntityTracker blockEntityTracker;
    private final OcclusionCullingManager occlusionCullingManager;
    private final AnimationManager animationManager;
    private final RenderingCompatibility renderingCompatibility;
    private final PerformanceMonitor performanceMonitor;
    private final DebugOverlay debugOverlay;
    private final TechOptimizerCommand command;

    private long clientTick;

    public TechOptimizerClient(IManagerRegistry registry, IEventBus modEventBus) {
        this.registry = registry;
        this.configManager = registry.getConfigManager();
        this.modDetectionManager = new ModDetectionManager(configManager);
        this.lodManager = new LODManager(configManager);
        this.adaptiveUpdateManager = new AdaptiveUpdateManager(configManager);
        this.blockEntityTracker = new BlockEntityTracker(
            configManager,
            modDetectionManager,
            lodManager,
            adaptiveUpdateManager
        );
        this.occlusionCullingManager = new OcclusionCullingManager();
        this.animationManager = new AnimationManager();
        this.renderingCompatibility = new RenderingCompatibility();
        this.performanceMonitor = new PerformanceMonitor();
        this.debugOverlay = new DebugOverlay(configManager, performanceMonitor);
        this.command = new TechOptimizerCommand(registry, performanceMonitor, this::reloadAll);

        for (TechModAdapter adapter : modDetectionManager.getRegisteredAdapters()) {
            registry.registerModAdapter(adapter);
        }
        registry.setMachineTracker(blockEntityTracker);
        registry.setRenderOptimizer(this);
        registry.setHudOverlay(debugOverlay);

        modEventBus.addListener(RegisterHudLayersEvent.class, debugOverlay::onRegisterHudLayers);

        IEventBus gameBus = NeoForge.EVENT_BUS;
        gameBus.addListener(ClientTickEvent.Post.class, this::onClientTickPost);
        gameBus.addListener(RegisterClientCommandsEvent.class, command::onRegisterClientCommands);
        gameBus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, this::onClientDisconnect);
        gameBus.addListener(LevelEvent.Unload.class, this::onLevelUnload);

        TechOptimizerCore.LOGGER.info(
            "TechOptimizerClient wired (adapters={}, compat={}).",
            modDetectionManager.getRegisteredAdapters().size(),
            renderingCompatibility.getCompatibilitySummary()
        );
    }

    public PerformanceMonitor getPerformanceMonitor() {
        return performanceMonitor;
    }

    public void reloadAll() {
        blockEntityTracker.clear();
        occlusionCullingManager.invalidateAll();
        animationManager.clear();
        modDetectionManager.clearCache();
        renderingCompatibility.refresh();
        performanceMonitor.resetAll();
        TechOptimizerCore.LOGGER.info("TechOptimizer caches cleared and detection/compatibility refreshed.");
    }

    private void onClientTickPost(ClientTickEvent.Post event) {
        clientTick++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 camPos = camera.position();
        blockEntityTracker.setCameraPosition(camPos.x, camPos.y, camPos.z);
        blockEntityTracker.onClientTick(clientTick);
        occlusionCullingManager.onClientTick(clientTick);
        animationManager.onClientTick(clientTick);

        performanceMonitor.recordTrackedDistribution(blockEntityTracker.getAllTrackedStates());
        performanceMonitor.endFrame(configManager.getPreset());
        performanceMonitor.beginFrame();
        animationManager.resetFrameCounters();
    }

    private void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        clearWorldState();
    }

    private void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clearWorldState();
        }
    }

    private void clearWorldState() {
        blockEntityTracker.clear();
        occlusionCullingManager.invalidateAll();
        animationManager.clear();
        performanceMonitor.resetAll();
    }

    @Override
    public boolean shouldExtractBlockEntity(BlockEntity blockEntity, @Nullable Frustum frustum) {
        DetectionResult detection = modDetectionManager.detect(blockEntity);
        if (renderingCompatibility.shouldBypassBlockEntityOptimization(
            detection.modId(),
            detection.blockEntityId()
        )) {
            performanceMonitor.recordMachineEvaluation(LodLevel.LOD0, true, false, true, false, false);
            return true;
        }

        Minecraft mc = Minecraft.getInstance();
        Vec3 camPos = mc.gameRenderer.mainCamera().position();
        BlockPos pos = blockEntity.getBlockPos();

        boolean conservativeFrustum = renderingCompatibility.shouldUseConservativeFrustumForShaders();
        boolean inFrustum = frustum == null || OcclusionCullingManager.isAabbInFrustum(
            frustum,
            conservativeFrustum ? new AABB(pos).inflate(1.0) : new AABB(pos)
        );

        VisualDecision decision = blockEntityTracker.evaluateBlockEntity(
            blockEntity,
            camPos.x,
            camPos.y,
            camPos.z,
            inFrustum
        );

        boolean occluded = false;
        Level level = blockEntity.getLevel();
        if (decision.shouldExtractAndSubmit()
            && level != null
            && configManager.isOcclusionCullingEnabled()
            && renderingCompatibility.canUseOcclusionCulling()
            && !detection.whitelisted()) {
            boolean visible = occlusionCullingManager.isVisible(
                level,
                pos,
                camPos.x,
                camPos.y,
                camPos.z,
                frustum,
                true
            );
            occluded = !visible;
            if (occluded) {
                blockEntityTracker.updateOcclusion(pos, true);
            }
        }

        boolean shouldRender = decision.shouldExtractAndSubmit() && !occluded;
        boolean animActive = decision.shouldAnimate() && shouldRender;
        boolean animSuspended = !animActive;
        boolean updateSaved = !shouldRender || decision.effectiveIntervalTicks() > 1;

        performanceMonitor.recordMachineEvaluation(
            decision.lodLevel(),
            shouldRender,
            !shouldRender,
            animActive,
            animSuspended,
            updateSaved
        );
        return shouldRender;
    }

    @Override
    public boolean shouldAnimateBlockEntity(BlockEntity blockEntity) {
        if (!configManager.isAnimationOptimizationEnabled()) {
            return true;
        }
        DetectionResult detection = modDetectionManager.detect(blockEntity);
        if (renderingCompatibility.shouldBypassAnimationForInstancing(
            detection.modId(),
            detection.blockEntityId()
        )) {
            return true;
        }
        TrackedMachineState state = blockEntityTracker.getTrackedState(blockEntity.getBlockPos()).orElse(null);
        if (state == null) {
            return true;
        }
        if (state.whitelisted()) {
            return true;
        }
        return animationManager.shouldAnimate(blockEntity.getBlockPos(), state.lodLevel(), clientTick);
    }

    @Override
    public boolean shouldSpawnParticle(double x, double y, double z) {
        if (!configManager.getPreset().isThrottleParticles()) {
            return true;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        TrackedMachineState state = blockEntityTracker.getTrackedState(pos).orElse(null);
        if (state == null || state.whitelisted()) {
            return true;
        }
        if (state.occluded() || !state.lodLevel().shouldRenderParticles()) {
            performanceMonitor.recordParticleAvoided();
            return false;
        }
        return true;
    }

    @Override
    public PerformanceSnapshot getSnapshot() {
        return performanceMonitor.getSnapshot();
    }

    @Override
    public void resetFrameCounters() {
        performanceMonitor.resetFrameCounters();
        animationManager.resetFrameCounters();
    }
}
