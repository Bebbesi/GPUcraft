package com.oalgocraft.core.network;

import com.oalgocraft.core.rules.RulesManager;
import com.oalgocraft.core.sync.ClientState;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    private ModNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(AgeStatePayload.TYPE, AgeStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientState.setAge(payload.age())));
        registrar.playToClient(RulesSyncPayload.TYPE, RulesSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> RulesManager.setClientFromJson(payload.json())));
    }
}
