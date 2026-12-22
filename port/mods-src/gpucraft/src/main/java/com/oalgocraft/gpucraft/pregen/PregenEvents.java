package com.oalgocraft.gpucraft.pregen;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.gpu.CudaNative;
import com.oalgocraft.gpucraft.gpu.CudaTerrainEngine;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class PregenEvents {
    private PregenEvents() {}

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        GpuCraft.PREGEN.resume();
        GpuCraft.TERRAIN_ENGINE.initForServer(event.getServer().getRunningThread());
        GpuCraft.LOG.info("GPUCraft CUDA device probe: {}", CudaNative.probe());
        if (CudaNative.isLoaded() && !GpuCraft.TERRAIN_ENGINE.dispatcher().isWgaccelDeferred()
                && !GpuCraft.TERRAIN_ENGINE.isGpuCertified()) {
            CudaTerrainEngine.ParityReport report = GpuCraft.TERRAIN_ENGINE.verifyParity();
            GpuCraft.LOG.info("GPUCraft pre-worldgen CUDA parity check: {}", report.summary());
        }
    }

    public static void onServerStarting(ServerStartingEvent event) {
        GpuCraft.PREGEN.resume();
        GpuCraft.TERRAIN_ENGINE.dispatcher().setServerMainThread(event.getServer().getRunningThread());
        if (CudaNative.isLoaded() && !GpuCraft.TERRAIN_ENGINE.dispatcher().isWgaccelDeferred()
                && !GpuCraft.TERRAIN_ENGINE.isGpuCertified()) {
            CudaTerrainEngine.ParityReport report = GpuCraft.TERRAIN_ENGINE.verifyParity();
            GpuCraft.LOG.info("GPUCraft startup CUDA parity check: {}", report.summary());
        }
    }

    public static void onServerStarted(ServerStartedEvent event) {
        GpuCraft.PASSIVE.startForServer(event.getServer());
        GpuCraft.METRICS_EXPORTER.startForServer(event.getServer());
    }

    public static void onServerTickPre(ServerTickEvent.Pre event) {
        GpuCraft.PASSIVE.onServerTickPre();
    }

    public static void onServerTickPost(ServerTickEvent.Post event) {
        GpuCraft.PREGEN.tick(event.getServer(), event.hasTime());
        GpuCraft.PASSIVE.onServerTickPost(event.getServer(), event.hasTime());
        GpuCraft.METRICS_EXPORTER.onServerTickPost(event.getServer());
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        shutdownAll();
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        shutdownAll();
    }

    private static void shutdownAll() {
        GpuCraft.LOG.info("GPUCraft shutting down passive pre-generator, manual scheduler, telemetry exporter, and CUDA terrain engine.");
        GpuCraft.METRICS_EXPORTER.shutdown();
        GpuCraft.PASSIVE.shutdown();
        GpuCraft.PREGEN.shutdown();
        GpuCraft.TERRAIN_ENGINE.shutdown();
        GpuCraft.REGION_INDEX.clear();
        GpuCraft.CHUNK_LOCKS.clear();
    }
}
