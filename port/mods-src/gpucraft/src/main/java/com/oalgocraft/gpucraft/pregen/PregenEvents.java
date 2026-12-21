package com.oalgocraft.gpucraft.pregen;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.gpu.CudaNative;
import com.oalgocraft.gpucraft.gpu.CudaTerrainEngine;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class PregenEvents {
    private PregenEvents() {}

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        GpuCraft.PREGEN.resume();
        GpuCraft.LOG.info("GPUCraft CUDA device probe: {}", CudaNative.probe());
        if (CudaNative.isLoaded() && !GpuCraft.TERRAIN_ENGINE.isGpuCertified()) {
            CudaTerrainEngine.ParityReport report = GpuCraft.TERRAIN_ENGINE.verifyParity();
            GpuCraft.LOG.info("GPUCraft pre-worldgen CUDA parity check: {}", report.summary());
        }
    }

    public static void onServerStarting(ServerStartingEvent event) {
        GpuCraft.PREGEN.resume();
        if (CudaNative.isLoaded() && !GpuCraft.TERRAIN_ENGINE.isGpuCertified()) {
            CudaTerrainEngine.ParityReport report = GpuCraft.TERRAIN_ENGINE.verifyParity();
            GpuCraft.LOG.info("GPUCraft startup CUDA parity check: {}", report.summary());
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        GpuCraft.PREGEN.tick(event.getServer(), event.hasTime());
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        GpuCraft.LOG.info("GPUCraft shutting down scheduler and CUDA terrain engine.");
        GpuCraft.PREGEN.shutdown();
        GpuCraft.TERRAIN_ENGINE.shutdown();
    }
}
