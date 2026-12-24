package com.oalgocraft.gpucraft.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Locale;

/**
 * Server-side configuration for GPUCraft v2.0.
 *
 * <p>Registered as {@code ModConfig.Type.LOCAL} (NOT {@code SYNCED}) so NeoForge sends
 * zero config-sync packets during client handshake, keeping GPUCraft 100% server-side-only.
 * Runtime setters also work cleanly in unit tests before NeoForge loads the TOML file.
 */
public final class GpuCraftConfig {
    public enum WgAccelConflictMode {
        DEFER_COMPUTE,
        OVERRIDE,
        DISABLE_GPU
    }

    public static final ModConfigSpec SPEC;

    // [general]
    private static final ModConfigSpec.EnumValue<WgAccelConflictMode> WGACCEL_CONFLICT_MODE;
    private static final ModConfigSpec.BooleanValue ENABLE_TELEMETRY_LOGGING;
    private static final ModConfigSpec.IntValue TELEMETRY_LOG_INTERVAL_SEC;

    // [gpu]
    private static final ModConfigSpec.ConfigValue<String> GPU_MODE;
    private static final ModConfigSpec.IntValue STREAM_COUNT;
    private static final ModConfigSpec.IntValue VRAM_BUDGET_MB;
    private static final ModConfigSpec.IntValue MIN_FREE_VRAM_RESERVE_MB;
    private static final ModConfigSpec.IntValue PINNED_HOST_CAP_MB;
    private static final ModConfigSpec.IntValue MIN_VOLUME_CELLS;
    private static final ModConfigSpec.IntValue MIN_WORK_UNITS;
    private static final ModConfigSpec.BooleanValue ADAPTIVE_TUNER_ENABLED;
    private static final ModConfigSpec.BooleanValue ENABLE_GPU_BIOMES;
    private static final ModConfigSpec.BooleanValue FORCE_BIOMES_WITH_BIOLITH;
    private static final ModConfigSpec.BooleanValue ALLOW_GPU_ON_MAIN_THREAD;

    // [active_unison]
    private static final ModConfigSpec.BooleanValue ACTIVE_UNISON_ENABLED;
    private static final ModConfigSpec.BooleanValue OVERFLOW_TO_CPU_IMMEDIATELY;

    // [passive_pregen]
    private static final ModConfigSpec.BooleanValue PASSIVE_ENABLED;
    private static final ModConfigSpec.BooleanValue PASSIVE_REQUIRE_GPU;
    private static final ModConfigSpec.IntValue PASSIVE_DEFAULT_RADIUS_BLOCKS;
    private static final ModConfigSpec.IntValue PASSIVE_UNEXPLORED_CHUNK_THRESHOLD;
    private static final ModConfigSpec.IntValue PASSIVE_MAX_IN_FLIGHT_GLOBAL;
    private static final ModConfigSpec.IntValue PASSIVE_MAX_IN_FLIGHT_PER_DIM;
    private static final ModConfigSpec.IntValue PASSIVE_MAX_DISPATCHES_PER_TICK;
    private static final ModConfigSpec.IntValue PASSIVE_MAX_PENDING_LOADED_CHUNKS;
    private static final ModConfigSpec.BooleanValue PASSIVE_BATCHING_ENABLED;
    private static final ModConfigSpec.IntValue PASSIVE_BATCH_WINDOW_MICROS;
    private static final ModConfigSpec.IntValue PASSIVE_SLOT_WAIT_MS;
    private static final ModConfigSpec.IntValue PASSIVE_MIN_WORK_UNITS;
    private static final ModConfigSpec.BooleanValue PASSIVE_YIELD_WHEN_PLAYERS_ONLINE;
    private static final ModConfigSpec.BooleanValue PASSIVE_YIELD_ON_ACTIVE_BURST;
    private static final ModConfigSpec.IntValue PASSIVE_ACTIVE_BURST_THRESHOLD;
    private static final ModConfigSpec.IntValue PASSIVE_YIELD_COOLDOWN_SEC;
    private static final ModConfigSpec.DoubleValue PASSIVE_THROTTLE_MSPT;
    private static final ModConfigSpec.DoubleValue PASSIVE_PAUSE_MSPT;
    private static final ModConfigSpec.DoubleValue PASSIVE_MAX_HEAP_FRACTION;
    private static final ModConfigSpec.IntValue PASSIVE_MIN_FREE_DISK_GB;
    private static final ModConfigSpec.IntValue PASSIVE_RESCAN_INTERVAL_SEC;
    private static final ModConfigSpec.IntValue PASSIVE_CHECKPOINT_INTERVAL_SEC;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> PASSIVE_EXCLUDED_DIMS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> PASSIVE_INCLUDED_DIMS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("general");
        WGACCEL_CONFLICT_MODE = b
                .comment("Behavior if wgaccel is also present in mods/: DEFER_COMPUTE (safe default), OVERRIDE, DISABLE_GPU")
                .defineEnum("wgaccelConflictMode", WgAccelConflictMode.DEFER_COMPUTE);
        ENABLE_TELEMETRY_LOGGING = b
                .comment("Enable periodic time-gated telemetry logs (never spams per-dispatch)")
                .define("enableTelemetryLogging", true);
        TELEMETRY_LOG_INTERVAL_SEC = b
                .comment("Minimum seconds between periodic telemetry log lines")
                .defineInRange("telemetryLogIntervalSec", 60, 10, 3600);
        b.pop();

        b.push("gpu");
        GPU_MODE = b
                .comment("Compute dispatch mode: AUTO (Mode 1 Hybrid CPU+GPU Unison), GPU_PREFERRED, CPU_ONLY")
                .define("mode", "AUTO");
        STREAM_COUNT = b
                .comment("Concurrent non-blocking CUDA streams (2..24)")
                .defineInRange("streamCount", 16, 2, 24);
        VRAM_BUDGET_MB = b
                .comment("Strict hard cap on GPUCraft VRAM allocations in MiB (128..1536)")
                .defineInRange("vramBudgetMb", 512, 128, 1536);
        MIN_FREE_VRAM_RESERVE_MB = b
                .comment("Untouched free VRAM reserve in MiB to protect host AI workloads (512..4096)")
                .defineInRange("minFreeVramReserveMb", 1536, 512, 4096);
        PINNED_HOST_CAP_MB = b
                .comment("Maximum page-locked host staging RAM in MiB (32..512)")
                .defineInRange("pinnedHostCapMb", 128, 32, 512);
        MIN_VOLUME_CELLS = b
                .comment("Minimum DensityVolume cell count for active Mode 1 GPU dispatch (512 admits Nether/modded 5x33x5 = 825 and Overworld 5x49x5 = 1225 NoiseChunks)")
                .defineInRange("minVolumeCells", 512, 256, 65536);
        MIN_WORK_UNITS = b
                .comment("Minimum work units (cells * noiseLayers) for active Mode 1 GPU dispatch (keeps 1225x1 on CPU, routes 4+ octave chunk stacks to GPU)")
                .defineInRange("minWorkUnits", 4096, 512, 262144);
        ADAPTIVE_TUNER_ENABLED = b
                .comment("Enable startup calibration + EWMA CPU-vs-GPU cost model")
                .define("adaptiveTunerEnabled", true);
        ENABLE_GPU_BIOMES = b
                .comment("Enable CUDA Climate$RTree biome lookup for MultiNoiseBiomeSource")
                .define("enableGpuBiomes", true);
        FORCE_BIOMES_WITH_BIOLITH = b
                .comment("Keep false to preserve Biolith post-RTree biome replacements")
                .define("forceBiomesWithBiolith", false);
        ALLOW_GPU_ON_MAIN_THREAD = b
                .comment("Keep false so the server tick thread NEVER waits on GPU synchronization")
                .define("allowGpuOnMainThread", false);
        b.pop();

        b.push("active_unison");
        ACTIVE_UNISON_ENABLED = b
                .comment("Mode 1: Active Hybrid CPU + GPU Chunk Preparation in Unison")
                .define("enabled", true);
        OVERFLOW_TO_CPU_IMMEDIATELY = b
                .comment("0-wait CAS CUDA stream claim: when all GPU streams are busy, immediately execute on calling CPU worker")
                .define("overflowToCpuImmediately", true);
        b.pop();

        b.push("passive_pregen");
        PASSIVE_ENABLED = b
                .comment("Mode 2: Auto-start passive GPU-heavy background pre-generation for unexplored dimensions & never-loaded chunks")
                .define("enabled", true);
        PASSIVE_REQUIRE_GPU = b
                .comment("Keep Mode 2 GPU-heavy: pause passive pregen if GPU is unavailable or under host VRAM pressure")
                .define("requireGpu", true);
        PASSIVE_DEFAULT_RADIUS_BLOCKS = b
                .comment("Default spiral radius in blocks for auto-discovered dimensions")
                .defineInRange("defaultRadiusBlocks", 1024, 16, 32768);
        PASSIVE_UNEXPLORED_CHUNK_THRESHOLD = b
                .comment("Dimensions with <= this many existing .mca chunks are classified UNEXPLORED (priority 10)")
                .defineInRange("unexploredChunkThreshold", 64, 0, 10000);
        PASSIVE_MAX_IN_FLIGHT_GLOBAL = b
                .comment("Maximum concurrent passive chunks globally (1..16)")
                .defineInRange("maxInFlightGlobal", 4, 1, 16);
        PASSIVE_MAX_IN_FLIGHT_PER_DIM = b
                .comment("Maximum concurrent passive chunks per dimension (1..8)")
                .defineInRange("maxInFlightPerDimension", 2, 1, 8);
        PASSIVE_MAX_DISPATCHES_PER_TICK = b
                .comment("Maximum passive chunk dispatches per server tick (1..4)")
                .defineInRange("maxDispatchesPerTick", 1, 1, 4);
        PASSIVE_MAX_PENDING_LOADED_CHUNKS = b
                .comment("Loaded chunk delta backpressure cap so ChunkMap unloads & flushes passive chunks cleanly")
                .defineInRange("maxPendingLoadedChunks", 64, 8, 512);
        PASSIVE_BATCHING_ENABLED = b
                .comment("Enable micro-batching of concurrent passive NoiseStack volumes into 1 GPU launch")
                .define("batchingEnabled", true);
        PASSIVE_BATCH_WINDOW_MICROS = b
                .comment("Micro-batching coalescing window in microseconds (0..2000)")
                .defineInRange("batchWindowMicros", 400, 0, 2000);
        PASSIVE_SLOT_WAIT_MS = b
                .comment("Blocking wait (ms) for a passive GPU stream slot using cudaEventBlockingSync (0..10)")
                .defineInRange("passiveSlotWaitMs", 2, 0, 10);
        PASSIVE_MIN_WORK_UNITS = b
                .comment("Lower GPU work-unit threshold for Mode 2 passive chunks so GPU absorbs maximum compute")
                .defineInRange("passiveMinWorkUnits", 1024, 256, 65536);
        PASSIVE_YIELD_WHEN_PLAYERS_ONLINE = b
                .comment("Immediately yield Mode 2 whenever players > 0")
                .define("yieldWhenPlayersOnline", true);
        PASSIVE_YIELD_ON_ACTIVE_BURST = b
                .comment("Immediately yield Mode 2 when live non-passive chunk loads exceed threshold/sec")
                .define("yieldOnActiveChunkBurst", true);
        PASSIVE_ACTIVE_BURST_THRESHOLD = b
                .comment("Live non-passive chunk loads per second triggering instant Mode 2 yield")
                .defineInRange("activeBurstThresholdPerSec", 4, 1, 200);
        PASSIVE_YIELD_COOLDOWN_SEC = b
                .comment("Cooldown seconds after player/active burst before resuming Mode 2")
                .defineInRange("yieldCooldownSeconds", 15, 1, 600);
        PASSIVE_THROTTLE_MSPT = b
                .comment("Drop Mode 2 to 1 in-flight chunk when MSPT >= this value")
                .defineInRange("throttleMspt", 18.0, 5.0, 100.0);
        PASSIVE_PAUSE_MSPT = b
                .comment("Pause Mode 2 dispatches when MSPT >= this value")
                .defineInRange("pauseMspt", 25.0, 5.0, 150.0);
        PASSIVE_MAX_HEAP_FRACTION = b
                .comment("Pause Mode 2 if JVM heap occupancy exceeds this fraction (0.50..0.95)")
                .defineInRange("maxHeapFraction", 0.82, 0.50, 0.95);
        PASSIVE_MIN_FREE_DISK_GB = b
                .comment("Pause Mode 2 if usable world disk space falls below this GiB threshold")
                .defineInRange("minFreeDiskGb", 10, 1, 500);
        PASSIVE_RESCAN_INTERVAL_SEC = b
                .comment("Periodic dimension & .mca header rescan interval in seconds")
                .defineInRange("rescanIntervalSeconds", 60, 10, 3600);
        PASSIVE_CHECKPOINT_INTERVAL_SEC = b
                .comment("Atomic JSON checkpoint save interval in seconds")
                .defineInRange("checkpointIntervalSeconds", 60, 10, 3600);
        PASSIVE_EXCLUDED_DIMS = b
                .comment("Dimension IDs (or regexes prefixed with 'regex:') excluded from Mode 2 passive pregen")
                .defineListAllowEmpty("excludedDimensions", List.of(), () -> "", o -> o instanceof String);
        PASSIVE_INCLUDED_DIMS = b
                .comment("Optional whitelist of dimension IDs for Mode 2 (empty = all loaded non-excluded dimensions)")
                .defineListAllowEmpty("includedDimensions", List.of(), () -> "", o -> o instanceof String);
        b.pop();

        SPEC = b.build();
    }

    private GpuCraftConfig() {}

    public static boolean isLoaded() {
        return SPEC.isLoaded();
    }

    public static WgAccelConflictMode wgaccelConflictMode() {
        return isLoaded() ? WGACCEL_CONFLICT_MODE.get() : WgAccelConflictMode.DEFER_COMPUTE;
    }

    public static boolean enableTelemetryLogging() {
        return !isLoaded() || ENABLE_TELEMETRY_LOGGING.get();
    }

    public static int telemetryLogIntervalSec() {
        return isLoaded() ? TELEMETRY_LOG_INTERVAL_SEC.get() : 60;
    }

    public static String gpuMode() {
        return isLoaded() ? GPU_MODE.get().toUpperCase(Locale.ROOT) : "AUTO";
    }

    public static int streamCount() {
        return isLoaded() ? STREAM_COUNT.get() : 16;
    }

    public static int vramBudgetMb() {
        return isLoaded() ? VRAM_BUDGET_MB.get() : 512;
    }

    public static int minFreeVramReserveMb() {
        return isLoaded() ? MIN_FREE_VRAM_RESERVE_MB.get() : 1536;
    }

    public static int pinnedHostCapMb() {
        return isLoaded() ? PINNED_HOST_CAP_MB.get() : 128;
    }

    public static int minVolumeCells() {
        return isLoaded() ? MIN_VOLUME_CELLS.get() : 512;
    }

    public static int minWorkUnits() {
        return isLoaded() ? MIN_WORK_UNITS.get() : 4096;
    }

    public static boolean adaptiveTunerEnabled() {
        return !isLoaded() || ADAPTIVE_TUNER_ENABLED.get();
    }

    public static boolean enableGpuBiomes() {
        return !isLoaded() || ENABLE_GPU_BIOMES.get();
    }

    public static boolean forceBiomesWithBiolith() {
        return isLoaded() && FORCE_BIOMES_WITH_BIOLITH.get();
    }

    public static boolean allowGpuOnMainThread() {
        return isLoaded() && ALLOW_GPU_ON_MAIN_THREAD.get();
    }

    public static boolean activeUnisonEnabled() {
        return !isLoaded() || ACTIVE_UNISON_ENABLED.get();
    }

    public static boolean overflowToCpuImmediately() {
        return !isLoaded() || OVERFLOW_TO_CPU_IMMEDIATELY.get();
    }

    public static boolean passiveEnabled() {
        return !isLoaded() || PASSIVE_ENABLED.get();
    }

    public static boolean passiveRequireGpu() {
        return !isLoaded() || PASSIVE_REQUIRE_GPU.get();
    }

    public static int passiveDefaultRadiusBlocks() {
        return isLoaded() ? PASSIVE_DEFAULT_RADIUS_BLOCKS.get() : 1024;
    }

    public static int passiveUnexploredChunkThreshold() {
        return isLoaded() ? PASSIVE_UNEXPLORED_CHUNK_THRESHOLD.get() : 64;
    }

    public static int passiveMaxInFlightGlobal() {
        return isLoaded() ? PASSIVE_MAX_IN_FLIGHT_GLOBAL.get() : 4;
    }

    public static int passiveMaxInFlightPerDim() {
        return isLoaded() ? PASSIVE_MAX_IN_FLIGHT_PER_DIM.get() : 2;
    }

    public static int passiveMaxDispatchesPerTick() {
        return isLoaded() ? PASSIVE_MAX_DISPATCHES_PER_TICK.get() : 1;
    }

    public static int passiveMaxPendingLoadedChunks() {
        return isLoaded() ? PASSIVE_MAX_PENDING_LOADED_CHUNKS.get() : 64;
    }

    public static boolean passiveBatchingEnabled() {
        return !isLoaded() || PASSIVE_BATCHING_ENABLED.get();
    }

    public static int passiveBatchWindowMicros() {
        return isLoaded() ? PASSIVE_BATCH_WINDOW_MICROS.get() : 400;
    }

    public static int passiveSlotWaitMs() {
        return isLoaded() ? PASSIVE_SLOT_WAIT_MS.get() : 2;
    }

    public static int passiveMinWorkUnits() {
        return isLoaded() ? PASSIVE_MIN_WORK_UNITS.get() : 1024;
    }

    public static boolean passiveYieldWhenPlayersOnline() {
        return !isLoaded() || PASSIVE_YIELD_WHEN_PLAYERS_ONLINE.get();
    }

    public static boolean passiveYieldOnActiveBurst() {
        return !isLoaded() || PASSIVE_YIELD_ON_ACTIVE_BURST.get();
    }

    public static int passiveActiveBurstThreshold() {
        return isLoaded() ? PASSIVE_ACTIVE_BURST_THRESHOLD.get() : 4;
    }

    public static int passiveYieldCooldownSec() {
        return isLoaded() ? PASSIVE_YIELD_COOLDOWN_SEC.get() : 15;
    }

    public static double passiveThrottleMspt() {
        return isLoaded() ? PASSIVE_THROTTLE_MSPT.get() : 18.0;
    }

    public static double passivePauseMspt() {
        return isLoaded() ? PASSIVE_PAUSE_MSPT.get() : 25.0;
    }

    public static double passiveMaxHeapFraction() {
        return isLoaded() ? PASSIVE_MAX_HEAP_FRACTION.get() : 0.82;
    }

    public static int passiveMinFreeDiskGb() {
        return isLoaded() ? PASSIVE_MIN_FREE_DISK_GB.get() : 10;
    }

    public static int passiveRescanIntervalSec() {
        return isLoaded() ? PASSIVE_RESCAN_INTERVAL_SEC.get() : 60;
    }

    public static int passiveCheckpointIntervalSec() {
        return isLoaded() ? PASSIVE_CHECKPOINT_INTERVAL_SEC.get() : 60;
    }

    public static List<String> passiveExcludedDimensions() {
        return isLoaded() ? PASSIVE_EXCLUDED_DIMS.get().stream().map(Object::toString).toList() : List.of();
    }

    public static List<String> passiveIncludedDimensions() {
        return isLoaded() ? PASSIVE_INCLUDED_DIMS.get().stream().map(Object::toString).toList() : List.of();
    }
}
