package com.oalgocraft.core.events;

import com.oalgocraft.core.OalgoCraft;
import com.oalgocraft.core.rules.AgeLock;
import com.oalgocraft.core.rules.RulesManager;
import com.oalgocraft.core.sync.ClientState;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = OalgoCraft.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientState.reset();
        RulesManager.resetClient();
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var player = event.getEntity();
        if (player == null) return;
        int required = AgeLock.requiredAge(player, event.getItemStack());
        if (required <= AgeLock.playerAge(player)) return;
        event.getToolTip().clear();
        event.getToolTip().add(Component.literal("???"));
        event.getToolTip().add(Component.literal("Requires the " + RulesManager.forSide(true).rules().ageName(required))
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
