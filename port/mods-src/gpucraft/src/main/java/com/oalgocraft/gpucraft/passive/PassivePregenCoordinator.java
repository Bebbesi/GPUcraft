package com.oalgocraft.gpucraft.passive;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.config.GpuCraftConfig;
import com.oalgocraft.gpucraft.mixin.MinecraftServerAccessor;
import com.oalgocraft.gpucraft.pregen.ChunkSpiralCursor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Mode 2 — Passive GPU-Only Background Pre-Generator for Unexplored Dimensions & Never-Loaded Chunks.
 *
 * <p>Lifecycle & safety guarantees:
 * <ul>
 *   <li>Automatically discovers loaded dimensions, scanning Anvil {@code .mca} headers on a daemon I/O
 *       thread so {@code UNEXPLORED} dimensions receive priority 10 over {@code PARTIAL} (priority 4).</li>
 *   <li>Strictly skips already-generated chunks via 4-layer guard: {@link RegionBitmapIndex}, live
 *       {@link ChunkMap} presence check, {@link ChunkCoordLockTable}, and native {@code ChunkMap} futures.</li>
 *   <li>Yields instantaneously on players online, live chunk bursts, MSPT, JVM heap, disk space, or VRAM pressure.</li>
 *   <li>Per-dimension error circuit breaker isolates broken dimensions (e.g. feature cycles) after 8 consecutive
 *       errors without crashing the server or blocking healthy dimensions.</li>
 *   <li>100% daemon background threads with bounded shutdown drain and atomic JSON checkpointing -> {@code rc=0} on {@code /stop}.</li>
 * </ul>
 */
public final class PassivePregenCoordinator {
    public static final int CANDIDATE_QUEUE_CAP = 64;
    public static final int MAX_CONSECUTIVE_ERRORS_PER_DIM = 8;
    public static final int DIM_STICKINESS_DISPATCHES = 24;
    public static final long DEFAULT_IN_FLIGHT_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(45);
    private static final int AUTOSAVE_INTERVAL_TICKS = 6000;
    private static final int AUTOSAVE_GUARD_TICKS = 60;
    private static final int THROTTLED_TICK_INTERVAL = 4;

    public interface LevelBridge {
        boolean isChunkAlreadyLoaded(String dimId, ServerLevel level, int cx, int cz);

        int loadedChunkCount(String dimId, ServerLevel level);

        CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String dimId, ServerLevel level, int cx, int cz);

        default void releaseFullChunkTicket(String dimId, ServerLevel level, int cx, int cz) {
        }
    }

    private static final LevelBridge NATIVE_BRIDGE = new LevelBridge() {
        @Override
        public boolean isChunkAlreadyLoaded(String dimId, ServerLevel level, int cx, int cz) {
            if (level == null) return false;
            ChunkMap map = level.getChunkSource().chunkMap;
            long packed = ChunkPos.pack(cx, cz);
            var holder = map.getUpdatingChunkIfPresent(packed);
            if (holder == null) {
                holder = map.getVisibleChunkIfPresent(packed);
            }
            if (holder == null) {
                return false;
            }
            // Only skip if the chunk has genuinely reached ChunkStatus.FULL (never skip border proto-chunks!)
            return holder.getChunkIfPresentUnchecked(ChunkStatus.FULL) != null
                    || holder.getPersistedStatus() == ChunkStatus.FULL;
        }

        @Override
        public int loadedChunkCount(String dimId, ServerLevel level) {
            return level == null ? 0 : level.getChunkSource().getLoadedChunksCount();
        }

        @Override
        public CompletableFuture<ChunkResult<ChunkAccess>> requestFullChunk(String dimId, ServerLevel level, int cx, int cz) {
            return NonBlockingChunkTickets.requestFullChunkNonBlocking(
                    level, cx, cz, NonBlockingChunkTickets.PASSIVE_PREGEN_TICKET);
        }

        @Override
        public void releaseFullChunkTicket(String dimId, ServerLevel level, int cx, int cz) {
            NonBlockingChunkTickets.releaseChunkTicket(
                    level, cx, cz, NonBlockingChunkTickets.PASSIVE_PREGEN_TICKET);
        }
    };

    private record InFlightKey(String dimensionId, long packedPos) {
    }

    private static final class InFlightEntry {
        final PassiveDimTask task;
        final int cx;
        final int cz;
        final long packed;
        final long dispatchedAtNanos;
        final AtomicBoolean finished = new AtomicBoolean(false);

        InFlightEntry(PassiveDimTask task, int cx, int cz, long packed, long dispatchedAtNanos) {
            this.task = task;
            this.cx = cx;
            this.cz = cz;
            this.packed = packed;
            this.dispatchedAtNanos = dispatchedAtNanos;
        }
    }

    public static final class PassiveDimTask {
        final String dimensionId;
        final ServerLevel level;
        final Path regionDir;
        volatile DimensionDiscoveryService.Tier tier;
        volatile int priority;
        volatile int radiusBlocks;
        volatile ChunkSpiralCursor cursor;
        final Object queueLock = new Object();
        final java.util.ArrayDeque<ChunkSpiralCursor.Coordinate> candidates = new java.util.ArrayDeque<>(CANDIDATE_QUEUE_CAP);
        final AtomicInteger candidateSize = new AtomicInteger();
        final AtomicInteger inFlight = new AtomicInteger();
        final AtomicInteger consecutiveErrors = new AtomicInteger();
        final AtomicLong completed = new AtomicLong();
        final AtomicLong skippedExisting = new AtomicLong();
        final AtomicLong failed = new AtomicLong();
        final long startedAtNanos = System.nanoTime();
        volatile int baselineLoadedChunks;
        volatile boolean pausedByError;
        volatile boolean exhausted;
        volatile String lastError = "";

        PassiveDimTask(String dimensionId, ServerLevel level, Path regionDir,
                       DimensionDiscoveryService.Tier tier, int priority, int radiusBlocks,
                       ChunkSpiralCursor cursor, int baselineLoadedChunks) {
            this.dimensionId = dimensionId;
            this.level = level;
            this.regionDir = regionDir;
            this.tier = tier;
            this.priority = priority;
            this.radiusBlocks = radiusBlocks;
            this.cursor = cursor;
            this.baselineLoadedChunks = baselineLoadedChunks;
        }

        public String dimensionId() { return dimensionId; }
        public DimensionDiscoveryService.Tier tier() { return tier; }
        public int priority() { return priority; }
        public long completed() { return completed.get(); }
        public long skippedExisting() { return skippedExisting.get(); }
        public long failed() { return failed.get(); }
        public int inFlight() { return inFlight.get(); }
        public boolean pausedByError() { return pausedByError; }
        public boolean isComplete() { return exhausted && candidateSize.get() == 0 && inFlight.get() == 0; }
        public long totalChunks() { return cursor.total(); }

        public double chunksPerSecond() {
            long elapsed = Math.max(1L, System.nanoTime() - startedAtNanos);
            return completed.get() / (elapsed / 1_000_000_000.0);
        }

        public String statusLine() {
            String state = isComplete() ? "COMPLETE"
                    : pausedByError ? "PAUSED_ERROR"
                    : exhausted ? "DRAINING"
                    : "ACTIVE";
            return String.format(Locale.ROOT,
                    "  %s [%s p=%d]: gen=%d, skipped=%d, total=%d (%.1f ch/s), inFlight=%d, q=%d, fail=%d (%s)%s",
                    dimensionId, tier, priority,
                    completed.get(), skippedExisting.get(), totalChunks(),
                    chunksPerSecond(), inFlight.get(), candidateSize.get(), failed.get(), state,
                    lastError.isBlank() ? "" : " err=" + lastError);
        }
    }

    private final RegionBitmapIndex regionIndex;
    private final ChunkCoordLockTable lockTable;
    private final DimensionDiscoveryService discoveryService;
    private final PassiveYieldController yieldController;
    private final PregenCheckpointStore checkpointStore;
    private final LevelBridge levelBridge;

    private final ConcurrentHashMap<String, PassiveDimTask> tasks = new ConcurrentHashMap<>();
    private volatile PassiveDimTask[] taskSnapshot = new PassiveDimTask[0];
    private final ConcurrentHashMap<String, Integer> radiusOverrides = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<InFlightKey, InFlightEntry> inFlightEntries = new ConcurrentHashMap<>();
    private final AtomicInteger globalInFlight = new AtomicInteger();
    private final AtomicBoolean scanRunning = new AtomicBoolean();
    private final AtomicBoolean refillRunning = new AtomicBoolean();
    private final AtomicBoolean refillNeeded = new AtomicBoolean(true);

    private volatile MinecraftServer activeServer;
    private volatile Path worldDir;
    private volatile Path checkpointFile;
    private volatile int defaultRadiusBlocks = 1024;
    private volatile int unexploredThreshold = 64;
    private volatile int maxInFlightGlobal = 4;
    private volatile int maxInFlightPerDim = 2;
    private volatile int maxDispatchesPerTick = 1;
    private volatile int maxPendingLoadedChunks = 64;
    private volatile long inFlightTimeoutNanos = DEFAULT_IN_FLIGHT_TIMEOUT_NANOS;
    private volatile int weightedCursor;
    private volatile String stickyDimId;
    private int stickyDimDispatches;
    private int throttledTickSkipCounter;
    private volatile String lastDiscoverySummary = "";
    private int diskCheckTickCounter;

    private ScheduledExecutorService scannerExecutor;

    public PassivePregenCoordinator(RegionBitmapIndex regionIndex, ChunkCoordLockTable lockTable) {
        this(regionIndex, lockTable, new PassiveYieldController(), new PregenCheckpointStore(), NATIVE_BRIDGE);
    }

    public PassivePregenCoordinator(
            RegionBitmapIndex regionIndex,
            ChunkCoordLockTable lockTable,
            PassiveYieldController yieldController,
            PregenCheckpointStore checkpointStore,
            LevelBridge levelBridge
    ) {
        this.regionIndex = Objects.requireNonNull(regionIndex, "regionIndex");
        this.lockTable = Objects.requireNonNull(lockTable, "lockTable");
        this.discoveryService = new DimensionDiscoveryService(regionIndex);
        this.yieldController = Objects.requireNonNull(yieldController, "yieldController");
        this.checkpointStore = Objects.requireNonNull(checkpointStore, "checkpointStore");
        this.levelBridge = Objects.requireNonNull(levelBridge, "levelBridge");
    }

    public RegionBitmapIndex regionIndex() { return regionIndex; }
    public ChunkCoordLockTable lockTable() { return lockTable; }
    public PassiveYieldController yieldController() { return yieldController; }
    public int globalInFlight() { return globalInFlight.get(); }
    public Map<String, PassiveDimTask> tasks() { return tasks; }
    public long inFlightTimeoutNanos() { return inFlightTimeoutNanos; }

    public void setInFlightTimeoutNanos(long timeoutNanos) {
        this.inFlightTimeoutNanos = Math.max(TimeUnit.MILLISECONDS.toNanos(100), timeoutNanos);
    }

    public void applyConfig() {
        yieldController.applyConfig();
        this.defaultRadiusBlocks = GpuCraftConfig.passiveDefaultRadiusBlocks();
        this.unexploredThreshold = GpuCraftConfig.passiveUnexploredChunkThreshold();
        this.maxInFlightGlobal = GpuCraftConfig.passiveMaxInFlightGlobal();
        this.maxInFlightPerDim = GpuCraftConfig.passiveMaxInFlightPerDim();
        this.maxDispatchesPerTick = GpuCraftConfig.passiveMaxDispatchesPerTick();
        this.maxPendingLoadedChunks = GpuCraftConfig.passiveMaxPendingLoadedChunks();
    }

    public void configureBounds(int maxGlobal, int maxPerDim, int maxPerTick, int maxPendingLoaded) {
        this.maxInFlightGlobal = Math.max(1, maxGlobal);
        this.maxInFlightPerDim = Math.max(1, maxPerDim);
        this.maxDispatchesPerTick = Math.max(1, maxPerTick);
        this.maxPendingLoadedChunks = Math.max(8, maxPendingLoaded);
    }

    private PassiveDimTask[] refreshTaskSnapshot() {
        PassiveDimTask[] snap = tasks.values().toArray(new PassiveDimTask[0]);
        java.util.Arrays.sort(snap, java.util.Comparator.comparing(t -> t.dimensionId));
        this.taskSnapshot = snap;
        this.refillNeeded.set(true);
        return snap;
    }

    private PassiveDimTask[] getTaskSnapshot() {
        PassiveDimTask[] snap = this.taskSnapshot;
        if (snap.length != tasks.size()) {
            return refreshTaskSnapshot();
        }
        return snap;
    }

    public void setDefaultRadiusBlocks(int radiusBlocks) {
        int clamped = Math.max(16, Math.min(32768, radiusBlocks));
        this.defaultRadiusBlocks = clamped;
        for (PassiveDimTask task : getTaskSnapshot()) {
            if (!radiusOverrides.containsKey(task.dimensionId)) {
                updateTaskRadius(task, clamped);
            }
        }
    }

    public void setDimensionRadiusBlocks(String dimId, int radiusBlocks) {
        int clamped = Math.max(16, Math.min(32768, radiusBlocks));
        radiusOverrides.put(dimId, clamped);
        PassiveDimTask task = tasks.get(dimId);
        if (task != null) {
            updateTaskRadius(task, clamped);
        }
    }

    private void updateTaskRadius(PassiveDimTask task, int newRadiusBlocks) {
        int newRadiusChunks = (newRadiusBlocks + 15) / 16;
        synchronized (task.queueLock) {
            task.radiusBlocks = newRadiusBlocks;
            if (task.cursor.radius() != newRadiusChunks) {
                task.cursor = new ChunkSpiralCursor(newRadiusChunks);
                task.exhausted = false;
                task.candidates.clear();
                task.candidateSize.set(0);
                refillNeeded.set(true);
            }
        }
    }

    public void enable() {
        yieldController.setEnabled(true);
        yieldController.setManuallyPaused(false);
        resumeErroredTasks();
    }

    public void disable() {
        yieldController.setEnabled(false);
    }

    public void pause() {
        yieldController.setManuallyPaused(true);
    }

    public void resume() {
        yieldController.setManuallyPaused(false);
        resumeErroredTasks();
    }

    private void resumeErroredTasks() {
        for (PassiveDimTask task : getTaskSnapshot()) {
            if (task.pausedByError) {
                task.consecutiveErrors.set(0);
                task.pausedByError = false;
                refillNeeded.set(true);
            }
        }
    }

    /** Called on {@code ServerStartedEvent} once all worlds & dimensions are loaded. */
    public synchronized void startForServer(MinecraftServer server) {
        this.activeServer = server;
        applyConfig();
        yieldController.setShuttingDown(false);

        try {
            Path root = ((MinecraftServerAccessor) server).gpucraft$getStorageSource().getWorldDir();
            this.worldDir = root;
            this.checkpointFile = PregenCheckpointStore.resolvePath(root);
        } catch (Throwable ex) {
            GpuCraft.LOG.warn("GPUCraft could not resolve world storage dir for passive pregen: {}", ex.getMessage());
            this.worldDir = null;
            this.checkpointFile = null;
        }

        if (scannerExecutor == null || scannerExecutor.isShutdown()) {
            scannerExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "gpucraft-region-scanner");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            });
        }

        // Initial discovery scan immediately on daemon thread
        triggerDiscoveryScanAsync();

        int rescanSec = Math.max(10, GpuCraftConfig.passiveRescanIntervalSec());
        scannerExecutor.scheduleWithFixedDelay(this::runDiscoveryScanSafe, rescanSec, rescanSec, TimeUnit.SECONDS);

        int checkpointSec = Math.max(10, GpuCraftConfig.passiveCheckpointIntervalSec());
        scannerExecutor.scheduleWithFixedDelay(this::saveCheckpointSafe, checkpointSec, checkpointSec, TimeUnit.SECONDS);

        // Fast candidate refiller (every 250ms on daemon thread when queues need refilling)
        scannerExecutor.scheduleWithFixedDelay(this::refillCandidatesSafe, 250, 250, TimeUnit.MILLISECONDS);
    }

    public void triggerDiscoveryScanAsync() {
        ScheduledExecutorService exec = this.scannerExecutor;
        if (exec != null && !exec.isShutdown()) {
            exec.execute(this::runDiscoveryScanSafe);
        }
    }

    /** Synchronous discovery entry point (also directly usable in unit tests!). */
    public List<DimensionDiscoveryService.DiscoveredDimension> discoverDimensionsSync(
            List<DimensionDiscoveryService.DimensionInput> inputs,
            Map<String, ServerLevel> levelsById,
            PregenCheckpointStore.CheckpointState savedState
    ) {
        List<DimensionDiscoveryService.DiscoveredDimension> discovered = discoveryService.discover(
                inputs,
                unexploredThreshold,
                GpuCraftConfig.passiveExcludedDimensions(),
                GpuCraftConfig.passiveIncludedDimensions()
        );
        for (DimensionDiscoveryService.DiscoveredDimension d : discovered) {
            if (d.tier() == DimensionDiscoveryService.Tier.EXCLUDED || d.tier() == DimensionDiscoveryService.Tier.COMPLETE) {
                continue;
            }
            tasks.compute(d.dimensionId(), (id, existing) -> {
                if (existing != null) {
                    existing.tier = d.tier();
                    existing.priority = d.priority();
                    return existing;
                }
                ServerLevel lvl = levelsById == null ? null : levelsById.get(id);
                int radiusChunks = (d.targetRadiusBlocks() + 15) / 16;
                ChunkSpiralCursor cursor = new ChunkSpiralCursor(radiusChunks);
                long restoredCompleted = 0L;
                long restoredSkipped = 0L;
                long restoredFailed = 0L;
                if (savedState != null && savedState.dimensions != null) {
                    PregenCheckpointStore.DimensionCheckpoint cp = savedState.dimensions.get(id);
                    if (cp != null && cp.radiusChunks == radiusChunks) {
                        try {
                            cursor = ChunkSpiralCursor.restore(cp.toSnapshot());
                            restoredCompleted = cp.completed;
                            restoredSkipped = cp.skippedExisting;
                            restoredFailed = cp.failed;
                        } catch (RuntimeException ignored) {
                        }
                    }
                }
                int baseline = levelBridge.loadedChunkCount(id, lvl);
                PassiveDimTask task = new PassiveDimTask(
                        id, lvl, d.regionDir(), d.tier(), d.priority(),
                        d.targetRadiusBlocks(), cursor, baseline);
                task.completed.set(restoredCompleted);
                task.skippedExisting.set(restoredSkipped);
                task.failed.set(restoredFailed);
                task.exhausted = !cursor.hasNext();
                return task;
            });
        }
        refreshTaskSnapshot();
        return discovered;
    }

    private boolean isServerStoppingOrStopped(MinecraftServer server) {
        if (yieldController.isShuttingDown() || Thread.currentThread().isInterrupted()) {
            return true;
        }
        if (server != null) {
            try {
                if (server.isStopped() || !server.isRunning()) {
                    return true;
                }
            } catch (Throwable ignored) {
                return true;
            }
        }
        return false;
    }

    private void runDiscoveryScanSafe() {
        MinecraftServer server = this.activeServer;
        if (server == null || isServerStoppingOrStopped(server)) {
            if (server != null && !yieldController.isShuttingDown()) {
                shutdown();
            }
            return;
        }
        if (!scanRunning.compareAndSet(false, true)) {
            return;
        }
        try {
            yieldController.refreshDiskSpaceAsyncSafe(worldDir);
            List<DimensionDiscoveryService.DimensionInput> inputs = new ArrayList<>();
            Map<String, ServerLevel> levelsById = new ConcurrentHashMap<>();
            var storage = ((MinecraftServerAccessor) server).gpucraft$getStorageSource();
            for (ServerLevel level : server.getAllLevels()) {
                String dimId = level.dimension().identifier().toString();
                Path regDir = storage.getDimensionPath(level.dimension()).resolve("region");
                int radius = radiusOverrides.getOrDefault(dimId, defaultRadiusBlocks);
                inputs.add(new DimensionDiscoveryService.DimensionInput(dimId, regDir, radius));
                levelsById.put(dimId, level);
            }
            PregenCheckpointStore.CheckpointState saved =
                    checkpointFile != null ? checkpointStore.load(checkpointFile) : null;
            List<DimensionDiscoveryService.DiscoveredDimension> res = discoverDimensionsSync(inputs, levelsById, saved);
            long unexploredCount = res.stream().filter(d -> d.tier() == DimensionDiscoveryService.Tier.UNEXPLORED).count();
            long partialCount = res.stream().filter(d -> d.tier() == DimensionDiscoveryService.Tier.PARTIAL).count();
            String summaryKey = res.size() + ":" + unexploredCount + ":" + partialCount + ":" + tasks.size();
            if (!summaryKey.equals(lastDiscoverySummary)) {
                lastDiscoverySummary = summaryKey;
                GpuCraft.LOG.info("GPUCraft passive discovery: {} dimension(s) scanned ({} UNEXPLORED, {} PARTIAL, {} active tasks)",
                        res.size(), unexploredCount, partialCount, tasks.size());
            } else {
                GpuCraft.LOG.debug("GPUCraft passive discovery (unchanged): {} dimension(s) scanned ({} UNEXPLORED, {} PARTIAL, {} active tasks)",
                        res.size(), unexploredCount, partialCount, tasks.size());
            }
            refillCandidatesSync();
        } catch (Throwable ex) {
            GpuCraft.LOG.warn("GPUCraft passive dimension scan error: {}", ex.getMessage());
        } finally {
            scanRunning.set(false);
        }
    }

    private void refillCandidatesSafe() {
        MinecraftServer server = this.activeServer;
        if (isServerStoppingOrStopped(server)) {
            if (server != null && !yieldController.isShuttingDown()) {
                shutdown();
            }
            return;
        }
        if (!yieldController.isEnabled() || yieldController.isManuallyPaused()) {
            return;
        }
        if (getTaskSnapshot().length == 0 || !refillNeeded.compareAndSet(true, false)) {
            return;
        }
        if (!refillRunning.compareAndSet(false, true)) {
            refillNeeded.set(true);
            return;
        }
        try {
            boolean anyStillBelowCap = refillCandidatesInternal();
            if (anyStillBelowCap && !yieldController.isShuttingDown()) {
                refillNeeded.set(true);
            }
        } catch (Throwable ignored) {
        } finally {
            refillRunning.set(false);
        }
    }

    /** Refills never-loaded chunk candidates for all active tasks (runs on daemon thread or unit test). */
    public void refillCandidatesSync() {
        if (yieldController.isShuttingDown() || Thread.currentThread().isInterrupted()) {
            return;
        }
        refillCandidatesInternal();
    }

    private boolean refillCandidatesInternal() {
        boolean anyStillBelowCap = false;
        PassiveDimTask[] snap = getTaskSnapshot();
        for (int i = 0; i < snap.length; i++) {
            if (yieldController.isShuttingDown() || Thread.currentThread().isInterrupted()) {
                return false;
            }
            PassiveDimTask task = snap[i];
            if (task.exhausted || task.pausedByError) {
                continue;
            }
            if (task.candidateSize.get() >= CANDIDATE_QUEUE_CAP) {
                continue;
            }
            int scannedThisPass = 0;
            while (task.candidateSize.get() < CANDIDATE_QUEUE_CAP && scannedThisPass < 512) {
                if (yieldController.isShuttingDown() || Thread.currentThread().isInterrupted()) {
                    return false;
                }
                ChunkSpiralCursor.Coordinate coord;
                synchronized (task.queueLock) {
                    if (task.exhausted || task.candidates.size() >= CANDIDATE_QUEUE_CAP) {
                        break;
                    }
                    if (!task.cursor.hasNext()) {
                        task.exhausted = true;
                        break;
                    }
                    coord = task.cursor.next();
                    if (!task.cursor.hasNext()) {
                        task.exhausted = true;
                    }
                }
                scannedThisPass++;
                if (regionIndex.hasChunkOnDisk(task.dimensionId, task.regionDir, coord.x(), coord.z())) {
                    task.skippedExisting.incrementAndGet();
                    continue;
                }
                long packed = ChunkPos.pack(coord.x(), coord.z());
                if (lockTable.isLocked(task.dimensionId, packed)) {
                    continue;
                }
                synchronized (task.queueLock) {
                    task.candidates.addLast(coord);
                    task.candidateSize.set(task.candidates.size());
                }
            }
            if (!task.exhausted && !task.pausedByError && task.candidateSize.get() < CANDIDATE_QUEUE_CAP) {
                anyStillBelowCap = true;
            }
        }
        return anyStillBelowCap;
    }

    public void onServerTickPre() {
        yieldController.onTickPre();
    }

    public void onServerTickPost(MinecraftServer server, boolean hasTime) {
        yieldController.onTickPost();
        if (++diskCheckTickCounter >= 600) {
            diskCheckTickCounter = 0;
            ScheduledExecutorService exec = this.scannerExecutor;
            if (exec != null && !exec.isShutdown() && worldDir != null) {
                exec.execute(() -> yieldController.refreshDiskSpaceAsyncSafe(worldDir));
            }
        }

        int players = server.getPlayerList() == null ? 0 : server.getPlayerList().getPlayerCount();
        boolean gpuReady = GpuCraft.TERRAIN_ENGINE.dispatcher().isGpuReadyForPassive();
        boolean vramPressure = GpuCraft.TERRAIN_ENGINE.dispatcher().isVramPressurePaused();
        boolean autosaveWindow = isAutosaveWindowActive(server);
        tickWithInputs(System.nanoTime(), players, server.getAverageTickTimeNanos(), hasTime, gpuReady, vramPressure, autosaveWindow);
    }

    static boolean isAutosaveWindowActive(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        if (server.isCurrentlySaving()) {
            return true;
        }
        if (!server.isAutoSave()) {
            return false;
        }
        int tick = server.getTickCount();
        if (tick < AUTOSAVE_INTERVAL_TICKS - AUTOSAVE_GUARD_TICKS) {
            return false;
        }
        int phase = tick % AUTOSAVE_INTERVAL_TICKS;
        return phase >= (AUTOSAVE_INTERVAL_TICKS - AUTOSAVE_GUARD_TICKS) || phase <= AUTOSAVE_GUARD_TICKS;
    }

    /** Deterministic tick entry point for both live server and unit tests. */
    public int tickWithInputs(
            long nowNanos,
            int onlinePlayers,
            long averageTickNanos,
            boolean hasTime,
            boolean gpuAvailable,
            boolean vramPressure
    ) {
        return tickWithInputs(nowNanos, onlinePlayers, averageTickNanos, hasTime, gpuAvailable, vramPressure, false);
    }

    public int tickWithInputs(
            long nowNanos,
            int onlinePlayers,
            long averageTickNanos,
            boolean hasTime,
            boolean gpuAvailable,
            boolean vramPressure,
            boolean autosaveActive
    ) {
        reapTimedOutInFlight(nowNanos);

        PassiveYieldController.Decision decision = yieldController.evaluate(
                nowNanos, onlinePlayers, averageTickNanos, hasTime, gpuAvailable, vramPressure, autosaveActive);
        if (!decision.canDispatch() || tasks.isEmpty()) {
            updatePassiveOnlySessionFlag(nowNanos, onlinePlayers);
            return 0;
        }

        if (decision.throttled()) {
            if (++throttledTickSkipCounter < THROTTLED_TICK_INTERVAL) {
                updatePassiveOnlySessionFlag(nowNanos, onlinePlayers);
                return 0;
            }
            throttledTickSkipCounter = 0;
        } else {
            throttledTickSkipCounter = 0;
        }

        // Global pending loaded-chunk backpressure across all active dimensions
        int globalLoadedDelta = 0;
        PassiveDimTask[] snap = getTaskSnapshot();
        for (int i = 0; i < snap.length; i++) {
            PassiveDimTask t = snap[i];
            if (t.level != null) {
                globalLoadedDelta += Math.max(0, levelBridge.loadedChunkCount(t.dimensionId, t.level) - t.baselineLoadedChunks);
            }
        }
        if (globalLoadedDelta >= maxPendingLoadedChunks * 2) {
            updatePassiveOnlySessionFlag(nowNanos, onlinePlayers);
            return 0;
        }

        int inFlightLimit = decision.throttled() ? 1 : maxInFlightGlobal;
        int dispatchBudget = decision.throttled() ? 1 : maxDispatchesPerTick;
        int dispatchedCount = 0;

        for (int attempt = 0; attempt < dispatchBudget * 4 && dispatchedCount < dispatchBudget; attempt++) {
            if (globalInFlight.get() >= inFlightLimit) {
                break;
            }
            PassiveDimTask task = selectNextEligibleTask();
            if (task == null) {
                break;
            }

            // Per-dimension loaded-chunk / IOWorker backpressure guard
            if (task.level != null) {
                int loadedDelta = levelBridge.loadedChunkCount(task.dimensionId, task.level) - task.baselineLoadedChunks;
                if (loadedDelta >= maxPendingLoadedChunks) {
                    if (task.dimensionId.equals(stickyDimId)) {
                        stickyDimDispatches = DIM_STICKINESS_DISPATCHES; // rotate away from backpressured dim
                    }
                    continue;
                }
            }

            ChunkSpiralCursor.Coordinate coord;
            synchronized (task.queueLock) {
                coord = task.candidates.pollFirst();
                task.candidateSize.set(task.candidates.size());
            }
            if (coord == null) {
                refillNeeded.set(true);
                continue;
            }
            if (task.candidateSize.get() < CANDIDATE_QUEUE_CAP) {
                refillNeeded.set(true);
            }

            if (levelBridge.isChunkAlreadyLoaded(task.dimensionId, task.level, coord.x(), coord.z())) {
                task.skippedExisting.incrementAndGet();
                regionIndex.markGenerated(task.dimensionId, coord.x(), coord.z());
                continue;
            }

            long packed = ChunkPos.pack(coord.x(), coord.z());
            if (!lockTable.tryAcquirePassive(task.dimensionId, packed)) {
                continue;
            }

            dispatchPassiveChunk(task, coord, packed, nowNanos, onlinePlayers);
            dispatchedCount++;
        }
        updatePassiveOnlySessionFlag(nowNanos, onlinePlayers);
        return dispatchedCount;
    }

    private void updatePassiveOnlySessionFlag(long nowNanos, int onlinePlayers) {
        boolean idlePassive = globalInFlight.get() > 0
                && onlinePlayers == 0
                && !yieldController.isShuttingDown()
                && !yieldController.isActiveOrPlayerCoolingDown(nowNanos);
        PassiveChunkContext.setPassiveOnlySession(idlePassive);
    }

    private PassiveDimTask selectNextEligibleTask() {
        PassiveDimTask[] snap = getTaskSnapshot();
        if (snap.length == 0) {
            return null;
        }
        boolean hasUnexplored = false;
        for (int i = 0; i < snap.length; i++) {
            PassiveDimTask task = snap[i];
            if (!task.pausedByError && task.candidateSize.get() > 0
                    && task.tier == DimensionDiscoveryService.Tier.UNEXPLORED) {
                hasUnexplored = true;
                break;
            }
        }

        // Dimension-locality stickiness fast path (zero allocation): stay on 1 dimension for
        // DIM_STICKINESS_DISPATCHES chunks before rotating so only 1 ChunkMap / .mca region file is dirty at a time.
        String currentSticky = this.stickyDimId;
        if (currentSticky != null && stickyDimDispatches < DIM_STICKINESS_DISPATCHES) {
            for (int i = 0; i < snap.length; i++) {
                PassiveDimTask task = snap[i];
                if (task.pausedByError || task.candidateSize.get() <= 0) {
                    continue;
                }
                if (hasUnexplored && task.tier != DimensionDiscoveryService.Tier.UNEXPLORED) {
                    continue;
                }
                if (task.dimensionId.equals(currentSticky)) {
                    return task.inFlight.get() < maxInFlightPerDim ? task : null;
                }
            }
        }

        // Count eligible tasks in active tier (snap is already sorted by dimensionId)
        int eligibleCount = 0;
        for (int i = 0; i < snap.length; i++) {
            PassiveDimTask task = snap[i];
            if (task.pausedByError || task.candidateSize.get() <= 0) {
                continue;
            }
            if (hasUnexplored && task.tier != DimensionDiscoveryService.Tier.UNEXPLORED) {
                continue;
            }
            if (task.inFlight.get() < maxInFlightPerDim) {
                eligibleCount++;
            }
        }
        if (eligibleCount == 0) {
            return null;
        }

        int pickIdx = Math.floorMod(weightedCursor++, eligibleCount);
        PassiveDimTask chosen = nthEligible(snap, hasUnexplored, pickIdx);
        if (chosen != null && chosen.dimensionId.equals(currentSticky) && eligibleCount > 1) {
            pickIdx = Math.floorMod(weightedCursor++, eligibleCount);
            chosen = nthEligible(snap, hasUnexplored, pickIdx);
        }
        if (chosen != null) {
            this.stickyDimId = chosen.dimensionId;
            this.stickyDimDispatches = 0;
        }
        return chosen;
    }

    private PassiveDimTask nthEligible(PassiveDimTask[] snap, boolean unexploredOnly, int targetIdx) {
        int seen = 0;
        for (int i = 0; i < snap.length; i++) {
            PassiveDimTask task = snap[i];
            if (task.pausedByError || task.candidateSize.get() <= 0) {
                continue;
            }
            if (unexploredOnly && task.tier != DimensionDiscoveryService.Tier.UNEXPLORED) {
                continue;
            }
            if (task.inFlight.get() < maxInFlightPerDim) {
                if (seen == targetIdx) {
                    return task;
                }
                seen++;
            }
        }
        return null;
    }

    private void reapTimedOutInFlight(long nowNanos) {
        if (inFlightEntries.isEmpty()) {
            return;
        }
        long timeoutNanos = this.inFlightTimeoutNanos;
        long timeoutSec = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(timeoutNanos));
        for (Map.Entry<InFlightKey, InFlightEntry> mapEntry : inFlightEntries.entrySet()) {
            InFlightEntry entry = mapEntry.getValue();
            if (nowNanos - entry.dispatchedAtNanos < timeoutNanos) {
                continue;
            }
            if (!entry.finished.compareAndSet(false, true)) {
                continue;
            }
            inFlightEntries.remove(mapEntry.getKey(), entry);
            releaseInFlightResources(entry, true);
            recordTaskError(entry.task, "in-flight chunk timed out after " + timeoutSec + "s");
            GpuCraft.LOG.warn("GPUCraft passive pregen chunk ({},{}) in {} timed out after {}s; released ticket and slot",
                    entry.cx, entry.cz, entry.task.dimensionId, timeoutSec);
        }
    }

    private void releaseInFlightResources(InFlightEntry entry, boolean releaseTicket) {
        if (releaseTicket) {
            try {
                levelBridge.releaseFullChunkTicket(entry.task.dimensionId, entry.task.level, entry.cx, entry.cz);
            } catch (RuntimeException ex) {
                GpuCraft.LOG.debug("GPUCraft ignored passive ticket release error for ({},{}) in {}: {}",
                        entry.cx, entry.cz, entry.task.dimensionId, ex.getMessage());
            }
        }
        PassiveChunkContext.unmarkChunkPassive(entry.cx, entry.cz);
        lockTable.release(entry.task.dimensionId, entry.packed);
        entry.task.inFlight.decrementAndGet();
        if (globalInFlight.decrementAndGet() <= 0) {
            PassiveChunkContext.setPassiveOnlySession(false);
        }
    }

    private void dispatchPassiveChunk(
            PassiveDimTask task, ChunkSpiralCursor.Coordinate coord, long packed, long nowNanos, int onlinePlayers
    ) {
        if (task.dimensionId.equals(this.stickyDimId)) {
            this.stickyDimDispatches++;
        }
        task.inFlight.incrementAndGet();
        globalInFlight.incrementAndGet();
        PassiveChunkContext.markChunkPassive(coord.x(), coord.z());
        updatePassiveOnlySessionFlag(nowNanos, onlinePlayers);

        InFlightKey key = new InFlightKey(task.dimensionId, packed);
        InFlightEntry entry = new InFlightEntry(task, coord.x(), coord.z(), packed, nowNanos);
        inFlightEntries.put(key, entry);

        try {
            CompletableFuture<ChunkResult<ChunkAccess>> future =
                    levelBridge.requestFullChunk(task.dimensionId, task.level, coord.x(), coord.z());
            if (future == null) {
                throw new IllegalStateException("levelBridge.requestFullChunk returned null");
            }

            future.whenComplete((result, throwable) -> {
                if (!entry.finished.compareAndSet(false, true)) {
                    return;
                }
                inFlightEntries.remove(key, entry);
                try {
                    if (throwable != null) {
                        recordTaskError(task, throwable.toString());
                    } else if (result == null || !result.isSuccess()) {
                        recordTaskError(task, result == null ? "null chunk result" : result.getError());
                    } else {
                        task.completed.incrementAndGet();
                        task.consecutiveErrors.set(0);
                        regionIndex.markGenerated(task.dimensionId, coord.x(), coord.z());
                    }
                } finally {
                    releaseInFlightResources(entry, true);
                }
            });
        } catch (RuntimeException ex) {
            if (entry.finished.compareAndSet(false, true)) {
                inFlightEntries.remove(key, entry);
                recordTaskError(task, ex.toString());
                releaseInFlightResources(entry, false);
            }
            GpuCraft.LOG.error("GPUCraft passive pregen failed requesting ({},{}) in {}",
                    coord.x(), coord.z(), task.dimensionId, ex);
        }
    }

    private void recordTaskError(PassiveDimTask task, String error) {
        task.failed.incrementAndGet();
        task.lastError = error == null ? "unknown failure" : error;
        if (task.consecutiveErrors.incrementAndGet() >= MAX_CONSECUTIVE_ERRORS_PER_DIM) {
            task.pausedByError = true;
            GpuCraft.LOG.warn("GPUCraft passive pregen auto-paused {} after {} consecutive chunk errors: {}",
                    task.dimensionId, MAX_CONSECUTIVE_ERRORS_PER_DIM, task.lastError);
        }
    }

    /**
     * Called by {@code ServerChunkCacheMixin} / {@code ChunkEvent.Load} when a non-passive live
     * chunk request occurs. Promotes any matching passive lock to {@code ACTIVE_HANDOFF} and notifies
     * {@link PassiveYieldController} for instant yield.
     */
    public void onLiveChunkRequest(String dimensionId, int cx, int cz) {
        onLiveChunkRequest(dimensionId, cx, cz, System.nanoTime());
    }

    void onLiveChunkRequest(String dimensionId, int cx, int cz, long nowNanos) {
        PassiveChunkContext.setPassiveOnlySession(false);
        long packed = ChunkPos.pack(cx, cz);
        if (lockTable.promoteToActiveHandoff(dimensionId, packed)) {
            PassiveChunkContext.unmarkChunkPassive(cx, cz);
            yieldController.triggerCooldown(nowNanos);
        } else {
            yieldController.notifyLiveChunkActivity(nowNanos);
        }
    }

    public PregenCheckpointStore.CheckpointState buildCheckpointState() {
        PregenCheckpointStore.CheckpointState state = new PregenCheckpointStore.CheckpointState();
        for (PassiveDimTask task : getTaskSnapshot()) {
            state.dimensions.put(task.dimensionId, new PregenCheckpointStore.DimensionCheckpoint(
                    task.radiusBlocks,
                    task.cursor.snapshot(),
                    task.completed.get(),
                    task.skippedExisting.get(),
                    task.failed.get()
            ));
        }
        return state;
    }

    public void saveCheckpointSafe() {
        if (checkpointFile != null && !tasks.isEmpty()) {
            checkpointStore.saveAtomic(checkpointFile, buildCheckpointState());
        }
    }

    /** Clean, bounded shutdown guaranteed to leave zero non-daemon threads running. */
    public synchronized void shutdown() {
        yieldController.setShuttingDown(true);
        if (scannerExecutor != null) {
            scannerExecutor.shutdownNow();
            try {
                scannerExecutor.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            scannerExecutor = null;
        }
        saveCheckpointSafe();
        for (Map.Entry<InFlightKey, InFlightEntry> mapEntry : inFlightEntries.entrySet()) {
            InFlightEntry entry = mapEntry.getValue();
            if (entry.finished.compareAndSet(false, true)) {
                inFlightEntries.remove(mapEntry.getKey(), entry);
                releaseInFlightResources(entry, true);
            }
        }
        inFlightEntries.clear();
        globalInFlight.set(0);
        tasks.clear();
        taskSnapshot = new PassiveDimTask[0];
        refillNeeded.set(false);
        lockTable.clear();
        PassiveChunkContext.clear();
        stickyDimId = null;
        stickyDimDispatches = 0;
        lastDiscoverySummary = "";
        activeServer = null;
    }

    public List<String> statusLines() {
        List<String> lines = new ArrayList<>();
        long cd = yieldController.cooldownRemainingSec(System.nanoTime());
        lines.add(String.format(Locale.ROOT,
                "GPUCraft Mode 2 Passive Pre-Gen: state=%s%s, dims=%d, inFlight=%d/%d (%d/dim, %d/tick), "
                        + "locks=%d (handoffs=%d), mcaCache=%d regs (hits=%d, reads=%d), "
                        + "lastTick=%.1fms, heap=%.0f%%, disk=%sGB",
                yieldController.lastReason() == PassiveYieldController.YieldReason.NONE
                        ? "RUNNING" : "YIELDED_" + yieldController.lastReason(),
                cd > 0 ? " (cooldown " + cd + "s)" : "",
                tasks.size(),
                globalInFlight.get(), maxInFlightGlobal, maxInFlightPerDim, maxDispatchesPerTick,
                lockTable.activeLockCount(), lockTable.activeHandoffs(),
                regionIndex.cachedRegionCount(), regionIndex.cacheHits(), regionIndex.diskHeaderReads(),
                yieldController.lastTickMs(),
                yieldController.lastHeapFraction() * 100.0,
                yieldController.lastUsableDiskGb() >= 0 ? String.valueOf(yieldController.lastUsableDiskGb()) : "n/a"
        ));
        for (PassiveDimTask task : getTaskSnapshot()) {
            lines.add(task.statusLine());
        }
        return lines;
    }
}
