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
import com.techoptimizer.tracking.RenderStateCache;
import com.techoptimizer.ui.DebugOverlay;
import com.techoptimizer.update.AdaptiveUpdateManager;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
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
    private final RenderStateCache<BlockEntityRenderState> renderStateCache;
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
        this.renderStateCache = new RenderStateCache<>();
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
        gameBus.addListener(RenderFrameEvent.Pre.class, this::onRenderFramePre);
        gameBus.addListener(RenderFrameEvent.Post.class, this::onRenderFramePost);
        gameBus.addListener(RegisterClientCommandsEvent.class, command::onRegisterClientCommands);
        gameBus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, this::onClientDisconnect);
        gameBus.addListener(LevelEvent.Unload.class, this::onLevelUnload);
        gameBus.addListener(ChunkEvent.Unload.class, this::onChunkUnload);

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
        renderStateCache.clear();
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
        Level level = mc.level;
        if (level == null) {
            return;
        }

        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 camPos = camera.position();
        blockEntityTracker.setCameraPosition(camPos.x, camPos.y, camPos.z);
        blockEntityTracker.processAmortizedTick(
            clientTick,
            state -> isBlockEntityStillValid(level, state),
            pos -> {
                renderStateCache.invalidate(pos);
                animationManager.invalidate(pos);
                occlusionCullingManager.invalidateBlock(pos);
            }
        );
        occlusionCullingManager.onClientTick(clientTick);
        animationManager.onClientTick(clientTick);
    }

    private void onRenderFramePre(RenderFrameEvent.Pre event) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        performanceMonitor.beginFrame();
        animationManager.resetFrameCounters();
    }

    private void onRenderFramePost(RenderFrameEvent.Post event) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        performanceMonitor.recordTrackedDistribution(blockEntityTracker.getAllTrackedStates());
        performanceMonitor.endFrame(configManager.getPreset());
    }

    private void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        clearWorldState();
    }

    private void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clearWorldState();
        }
    }

    private void onChunkUnload(ChunkEvent.Unload event) {
        if (!event.getLevel().isClientSide()) {
            return;
        }
        ChunkPos chunkPos = event.getChunk().getPos();
        int chunkX = chunkPos.x();
        int chunkZ = chunkPos.z();
        blockEntityTracker.removeChunk(chunkX, chunkZ);
        renderStateCache.invalidateChunk(chunkX, chunkZ);
        animationManager.removeChunk(chunkX, chunkZ);
        occlusionCullingManager.invalidateChunk(chunkX, chunkZ);
    }

    private void clearWorldState() {
        blockEntityTracker.clear();
        renderStateCache.clear();
        occlusionCullingManager.invalidateAll();
        animationManager.clear();
        performanceMonitor.resetAll();
    }

    private boolean isBlockEntityStillValid(Level level, TrackedMachineState state) {
        BlockEntity blockEntity = level.getBlockEntity(state.pos());
        if (blockEntity == null) {
            return false;
        }
        DetectionResult current = modDetectionManager.detect(blockEntity);
        return current.blockEntityId().equals(state.blockEntityId());
    }

    @Override
    public ExtractionDecision evaluateRenderExtraction(
        BlockEntity blockEntity,
        @Nullable Frustum frustum,
        @Nullable AABB renderBounds,
        boolean hasBreakProgress
    ) {
        DetectionResult detection = modDetectionManager.detect(blockEntity);
        if (renderingCompatibility.shouldBypassBlockEntityOptimization(
            detection.modId(),
            detection.blockEntityId()
        )) {
            performanceMonitor.recordMachineEvaluation(LodLevel.LOD0, true, false, true, false, false);
            return ExtractionDecision.EXTRACT;
        }

        Minecraft mc = Minecraft.getInstance();
        Vec3 camPos = mc.gameRenderer.mainCamera().position();
        BlockPos pos = blockEntity.getBlockPos();

        AABB effectiveBounds = renderBounds != null ? renderBounds : new AABB(pos);
        boolean conservativeFrustum = renderingCompatibility.shouldUseConservativeFrustumForShaders();
        boolean inFrustum = frustum == null || OcclusionCullingManager.isAabbInFrustum(
            frustum,
            conservativeFrustum ? effectiveBounds.inflate(1.0) : effectiveBounds
        );

        VisualDecision decision = blockEntityTracker.evaluateBlockEntity(
            blockEntity,
            camPos.x,
            camPos.y,
            camPos.z,
            inFrustum
        );

        if (!inFrustum || decision.lodLevel() == LodLevel.SUSPENDED) {
            performanceMonitor.recordMachineEvaluation(decision.lodLevel(), false, true, false, true, true);
            return ExtractionDecision.CULL;
        }

        boolean occluded = false;
        Level level = blockEntity.getLevel();
        if (decision.shouldExtractAndSubmit()) {
            boolean isCriticalVisual = modDetectionManager.findAdapter(detection.modId())
                .map(adapter -> safeIsCriticalVisual(adapter, blockEntity))
                .orElse(false);

            if (level != null
                && configManager.isOcclusionCullingEnabled()
                && renderingCompatibility.canUseOcclusionCulling()
                && !detection.whitelisted()
                && !OcclusionCullingManager.shouldBypassOcclusionCulling(
                    detection.category(),
                    isCriticalVisual,
                    effectiveBounds
                )) {
                boolean visible = OcclusionCullingManager.isLargeBoundingBox(effectiveBounds, pos)
                    ? occlusionCullingManager.isBoxVisible(level, effectiveBounds, camPos.x, camPos.y, camPos.z)
                    : occlusionCullingManager.isVisible(level, pos, camPos.x, camPos.y, camPos.z, frustum, true);
                occluded = !visible;
                blockEntityTracker.updateOcclusion(pos, occluded);
            }
        } else {
            TrackedMachineState existingState = blockEntityTracker.getTrackedState(pos).orElse(null);
            occluded = existingState != null && existingState.occluded();
        }

        if (occluded) {
            performanceMonitor.recordMachineEvaluation(decision.lodLevel(), false, true, false, true, true);
            return ExtractionDecision.CULL;
        }

        if (!decision.shouldExtractAndSubmit()) {
            BlockEntityRenderState cached = renderStateCache.get(pos, blockEntity.getType(), hasBreakProgress);
            if (cached != null) {
                performanceMonitor.recordMachineEvaluation(decision.lodLevel(), true, false, false, true, true);
                return ExtractionDecision.useCached(cached);
            }
            // Cache miss or active breakProgress: allow one extraction to populate the cache.
            performanceMonitor.recordMachineEvaluation(
                decision.lodLevel(),
                true,
                false,
                decision.shouldAnimate(),
                !decision.shouldAnimate(),
                false
            );
            return ExtractionDecision.EXTRACT;
        }

        boolean animActive = decision.shouldAnimate();
        boolean animSuspended = !animActive;
        boolean updateSaved = decision.effectiveIntervalTicks() > 1;
        performanceMonitor.recordMachineEvaluation(
            decision.lodLevel(),
            true,
            false,
            animActive,
            animSuspended,
            updateSaved
        );
        return ExtractionDecision.EXTRACT;
    }

    @Override
    public void onRenderStateExtracted(
        BlockEntity blockEntity,
        @Nullable BlockEntityRenderState state,
        boolean hasBreakProgress
    ) {
        if (blockEntity == null) {
            return;
        }
        BlockPos pos = blockEntity.getBlockPos();
        if (hasBreakProgress) {
            renderStateCache.invalidate(pos);
            return;
        }
        if (state == null) {
            return;
        }
        if (renderStateCache.get(pos, blockEntity.getType(), false) != state) {
            renderStateCache.put(pos, state, blockEntity.getType());
        }
    }

    @Override
    public float adjustAnimationPartialTick(BlockEntity blockEntity, float rawPartialTick) {
        if (!configManager.isAnimationOptimizationEnabled()) {
            return rawPartialTick;
        }
        DetectionResult detection = modDetectionManager.detect(blockEntity);
        if (renderingCompatibility.shouldBypassAnimationForInstancing(
            detection.modId(),
            detection.blockEntityId()
        )) {
            return rawPartialTick;
        }
        TrackedMachineState state = blockEntityTracker.getTrackedState(blockEntity.getBlockPos()).orElse(null);
        if (state == null || state.whitelisted()) {
            return rawPartialTick;
        }
        return animationManager.getInterpolatedPartialTick(
            blockEntity.getBlockPos(),
            state.lodLevel(),
            clientTick,
            rawPartialTick
        );
    }

    @Override
    public boolean shouldExtractBlockEntity(BlockEntity blockEntity, @Nullable Frustum frustum) {
        return evaluateRenderExtraction(blockEntity, frustum, null, false).action() != ExtractionAction.CULL;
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
        if (state == null || state.whitelisted()) {
            return true;
        }
        return animationManager.shouldAnimate(blockEntity.getBlockPos(), state.lodLevel(), clientTick);
    }

    @Override
    public boolean shouldSpawnParticle(double x, double y, double z) {
        if (!configManager.isAnimationOptimizationEnabled() || !configManager.getPreset().isThrottleParticles()) {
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

    private static boolean safeIsCriticalVisual(TechModAdapter adapter, BlockEntity blockEntity) {
        try {
            return adapter.isCriticalVisualBlockEntity(blockEntity);
        } catch (Throwable ignored) {
            return false;
        }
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
