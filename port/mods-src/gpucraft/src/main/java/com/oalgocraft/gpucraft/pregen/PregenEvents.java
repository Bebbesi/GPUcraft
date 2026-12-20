package com.oalgocraft.gpucraft.pregen;

import com.oalgocraft.gpucraft.GpuCraft;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class PregenEvents {
    private PregenEvents() {}

    public static void onServerTick(ServerTickEvent.Post event) {
        GpuCraft.PREGEN.tick(event.getServer(), event.hasTime());
    }
}
