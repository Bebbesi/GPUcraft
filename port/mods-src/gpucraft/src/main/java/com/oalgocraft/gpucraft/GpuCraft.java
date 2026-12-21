package com.oalgocraft.gpucraft;

import com.mojang.logging.LogUtils;
import com.oalgocraft.gpucraft.command.GpuCraftCommands;
import com.oalgocraft.gpucraft.gpu.CudaTerrainEngine;
import com.oalgocraft.gpucraft.pregen.PregenEvents;
import com.oalgocraft.gpucraft.pregen.PregenScheduler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(GpuCraft.MOD_ID)
public final class GpuCraft {
    public static final String MOD_ID = "gpucraft";
    public static final Logger LOG = LogUtils.getLogger();
    public static final PregenScheduler PREGEN = new PregenScheduler();
    public static final CudaTerrainEngine TERRAIN_ENGINE = new CudaTerrainEngine();

    public GpuCraft(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(GpuCraftCommands::register);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerStarting);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerTick);
        NeoForge.EVENT_BUS.addListener(PregenEvents::onServerStopping);
        LOG.info("GPUCraft initialized; native Minecraft chunk generation remains authoritative.");
    }
}
