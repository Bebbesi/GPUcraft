package com.oalgocraft.gpucraft.telemetry;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.gpu.HybridUnisonDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lightweight, strictly server-side telemetry exporter writing {@code <serverDir>/.oalgo-metrics.json}
 * atomically every 40 ticks (2 seconds) on a daemon I/O thread for {@code OalgoCraft.Server.exe}.
 *
 * <p>Zero tick-thread file I/O, zero client packets, zero console spam, and clean deletion on shutdown.
 */
public final class ServerMetricsExporter {
    public static final String METRICS_FILENAME = ".oalgo-metrics.json";
    public static final int EXPORT_INTERVAL_TICKS = 40;

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public record PlayerSnapshot(
            String name,
            String uuid,
            int pingMs,
            String dimension,
            String gamemode,
            float health,
            float maxHealth,
            int food,
            int xpLevel,
            int x,
            int y,
            int z,
            boolean op
    ) {}

    public record MetricsSnapshot(
            int schemaVersion,
            long timestampMs,
            long uptimeSec,
            double tps,
            double mspt,
            int onlinePlayers,
            int maxPlayers,
            int spawnX,
            int spawnY,
            int spawnZ,
            long gpuActive,
            long gpuPassive,
            long gpuBiomes,
            long gpuCells,
            List<PlayerSnapshot> players
    ) {}

    private final AtomicReference<MetricsSnapshot> pendingSnapshot = new AtomicReference<>();
    private final AtomicBoolean writeScheduled = new AtomicBoolean();
    private volatile Path metricsFile;
    private volatile long startedAtMs;
    private volatile boolean shuttingDown;
    private int tickCounter;
    private ExecutorService writerExecutor;

    public synchronized void startForServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        startWithDirectory(server.getServerDirectory());
        // Export an immediate initial snapshot on ServerStartedEvent so TPS/MSPT appear right away
        captureAndSchedule(server);
    }

    /** Package-private entry point for unit tests. */
    synchronized void startWithDirectory(Path serverDir) {
        this.shuttingDown = false;
        this.startedAtMs = System.currentTimeMillis();
        this.tickCounter = 0;
        this.metricsFile = serverDir == null ? null : serverDir.resolve(METRICS_FILENAME);
        if (this.writerExecutor == null || this.writerExecutor.isShutdown()) {
            this.writerExecutor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "gpucraft-metrics-writer");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            });
        }
    }

    public void onServerTickPost(MinecraftServer server) {
        if (shuttingDown || server == null || metricsFile == null) {
            return;
        }
        if (++tickCounter < EXPORT_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        captureAndSchedule(server);
    }

    private void captureAndSchedule(MinecraftServer server) {
        try {
            double mspt = Math.max(0.0, server.getAverageTickTimeNanos() / 1_000_000.0);
            double tps = computeTpsFromMspt(mspt);
            long nowMs = System.currentTimeMillis();
            long uptimeSec = startedAtMs > 0L ? Math.max(0L, (nowMs - startedAtMs) / 1000L) : 0L;

            int spawnX = 0;
            int spawnY = 80;
            int spawnZ = 0;
            try {
                ServerLevel overworld = server.overworld();
                if (overworld != null) {
                    BlockPos pos = overworld.getRespawnData().pos();
                    spawnX = pos.getX();
                    spawnY = pos.getY();
                    spawnZ = pos.getZ();
                }
            } catch (Throwable ignored) {
            }

            PlayerList playerList = server.getPlayerList();
            int maxPlayers = playerList == null ? 0 : playerList.getMaxPlayers();
            List<PlayerSnapshot> playerSnapshots = new ArrayList<>();
            if (playerList != null) {
                for (ServerPlayer p : playerList.getPlayers()) {
                    String dim = p.level().dimension().identifier().toString();
                    String gm = p.gameMode() == null ? "survival" : p.gameMode().getName();
                    int ping = p.connection == null ? 0 : Math.max(0, p.connection.latency());
                    boolean isOp = false;
                    try {
                        isOp = playerList.isOp(p.nameAndId());
                    } catch (Throwable ignored) {
                    }
                    playerSnapshots.add(new PlayerSnapshot(
                            p.getScoreboardName(),
                            p.getStringUUID(),
                            ping,
                            dim,
                            gm,
                            round1(p.getHealth()),
                            round1(p.getMaxHealth()),
                            p.getFoodData().getFoodLevel(),
                            p.experienceLevel,
                            p.getBlockX(),
                            p.getBlockY(),
                            p.getBlockZ(),
                            isOp
                    ));
                }
            }

            HybridUnisonDispatcher disp = GpuCraft.TERRAIN_ENGINE.dispatcher();
            MetricsSnapshot snapshot = new MetricsSnapshot(
                    1,
                    nowMs,
                    uptimeSec,
                    round2(tps),
                    round2(mspt),
                    playerSnapshots.size(),
                    maxPlayers,
                    spawnX,
                    spawnY,
                    spawnZ,
                    disp.gpuActiveDispatches(),
                    disp.gpuPassiveDispatches(),
                    disp.gpuBiomeDispatches(),
                    disp.gpuCellsEvaluated(),
                    playerSnapshots
            );
            scheduleWrite(snapshot);
        } catch (Throwable ignored) {
            // Never impact server tick thread on telemetry capture
        }
    }

    void scheduleWrite(MetricsSnapshot snapshot) {
        if (shuttingDown || metricsFile == null || snapshot == null) {
            return;
        }
        pendingSnapshot.set(snapshot);
        if (writeScheduled.compareAndSet(false, true)) {
            ExecutorService exec = this.writerExecutor;
            if (exec != null && !exec.isShutdown()) {
                try {
                    exec.execute(this::drainWrites);
                } catch (RuntimeException ignored) {
                    writeScheduled.set(false);
                }
            } else {
                writeScheduled.set(false);
            }
        }
    }

    private void drainWrites() {
        try {
            while (!shuttingDown) {
                MetricsSnapshot next = pendingSnapshot.getAndSet(null);
                if (next == null) {
                    break;
                }
                writeAtomic(metricsFile, next);
            }
        } finally {
            writeScheduled.set(false);
            if (!shuttingDown && pendingSnapshot.get() != null && writeScheduled.compareAndSet(false, true)) {
                ExecutorService exec = this.writerExecutor;
                if (exec != null && !exec.isShutdown()) {
                    try {
                        exec.execute(this::drainWrites);
                    } catch (RuntimeException ignored) {
                        writeScheduled.set(false);
                    }
                } else {
                    writeScheduled.set(false);
                }
            }
        }
    }

    public static void writeAtomic(Path target, MetricsSnapshot snapshot) {
        if (target == null || snapshot == null) {
            return;
        }
        Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try {
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            String json = GSON.toJson(snapshot);
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
        }
    }

    public static double computeTpsFromMspt(double mspt) {
        if (mspt <= 50.0) {
            return 20.0;
        }
        return Math.min(20.0, Math.max(0.1, 1000.0 / mspt));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static float round1(float v) {
        return Math.round(v * 10.0F) / 10.0F;
    }

    public synchronized void shutdown() {
        shuttingDown = true;
        pendingSnapshot.set(null);
        if (writerExecutor != null) {
            writerExecutor.shutdownNow();
            try {
                writerExecutor.awaitTermination(1, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            writerExecutor = null;
        }
        Path file = this.metricsFile;
        this.metricsFile = null;
        if (file != null) {
            try {
                Files.deleteIfExists(file);
                Files.deleteIfExists(file.resolveSibling(file.getFileName().toString() + ".tmp"));
            } catch (IOException ignored) {
            }
        }
    }
}
