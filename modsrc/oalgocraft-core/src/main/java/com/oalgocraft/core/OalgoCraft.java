package com.oalgocraft.core;

import com.mojang.logging.LogUtils;
import com.oalgocraft.core.network.ModNetwork;
import com.oalgocraft.core.progression.QuestAgeProgression;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(OalgoCraft.MOD_ID)
public final class OalgoCraft {
    public static final String MOD_ID = "oalgocraft";
    public static final Logger LOG = LogUtils.getLogger();

    public OalgoCraft(IEventBus modBus) {
        modBus.addListener(ModNetwork::register);
        QuestAgeProgression.registerCompletionListener();
    }
}
