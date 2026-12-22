package com.oalgocraft.gpucraft;

import com.mojang.logging.LogUtils;
import com.oalgocraft.gpucraft.command.GpuCraftCommands;
import com.oalgocraft.gpucraft.config.GpuCraftConfig;
import com.oalgocraft.gpucraft.gpu.CudaTerrainEngine;
import com.oalgocraft.gpucraft.passive.ChunkCoordLockTable;
import com.oalgocraft.gpucraft.passive.PassivePregenCoordinator;
import com.oalgocraft.gpucraft.passive.RegionBitmapIndex;
import com.oalgocraft.gpucraft.pregen.PregenEvents;
import com.oalgocraft.gpucraft.pregen.PregenScheduler;
import com.oalgocraft.gpucraft.telemetry.ServerMetricsExporter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(GpuCraft.MOD_ID)
public final class GpuCraft {
    public static final String MOD_ID = "gpucraft";
    public static final String VERSION = "2.0.5";
    public static final Logger LOG = LogUtils.getLogger();

    public static final RegionBitmapIndex REGION_INDEX = new RegionBitmapIndex();
    public static final ChunkCoordLockTable CHUNK_LOCKS = new ChunkCoordLockTable();
    public static final PregenScheduler PREGEN = new PregenScheduler(CHUNK_LOCKS, REGION_INDEX);
    public static final PassivePregenCoordinator PASSIVE = new PassivePregenCoordinator(REGION_INDEX, CHUNK_LOCKS);
    public static final CudaTerrainEngine TERRAIN_ENGINE = new CudaTerrainEngine();
    public static final ServerMetricsExporter METRICS_EXPORTER = new ServerMetricsExporter();

    public GpuCraft(IEventBus modBus, ModContainer container) {
        // Strictly ModConfig.Type.LOCAL (NOT SYNCED) -> zero config-sync packets during client handshake!
        container.registerConfig(ModConfig.Type.LOCAL, GpuCraftConfig.SPEC, "gpucraft-server.toml");

        NeoForge.EVENT_BUS.addListener(GpuCraftCommands::register);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerStarting);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerStarted);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerTickPre);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerStopping);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerStopped);
        LOG.info("GPUCraft v{} initialized (Mode 1 Hybrid CPU+GPU Unison + Mode 2 Passive Pre-Gen + Live Telemetry); native MC chunk pipeline remains authoritative.", VERSION);
    }
}
