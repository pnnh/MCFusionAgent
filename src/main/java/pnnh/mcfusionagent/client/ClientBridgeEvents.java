package pnnh.mcfusionagent.client;

import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;

import pnnh.mcfusionagent.MCFusionAgent;
import pnnh.mcfusionagent.bridge.BridgeLifecycle;
import pnnh.mcfusionagent.query.RecipeIndex;

/**
 * Shows a one-shot chat notice when the local client finishes logging in after a bridge bind failure.
 */
@EventBusSubscriber(modid = MCFusionAgent.MOD_ID, value = Dist.CLIENT)
public final class ClientBridgeEvents {
    private ClientBridgeEvents() {}

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        String notice = BridgeLifecycle.pollFailureNotice();
        if (notice != null && event.getPlayer() != null) {
            event.getPlayer().displayClientMessage(Component.literal(notice), false);
        }
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        RecipeIndex.invalidate();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RecipeIndex.invalidate();
    }
}
