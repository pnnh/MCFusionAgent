package pnnh.mcfusionagent;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import pnnh.mcfusionagent.bridge.BridgeLifecycle;
import pnnh.mcfusionagent.config.BridgeModConfig;
import pnnh.mcfusionagent.query.GameRuntime;
import pnnh.mcfusionagent.query.RecipeIndex;

/**
 * MCFusionAgent entry: starts the in-process HTTP/MCP bridge.
 */
@Mod(MCFusionAgent.MOD_ID)
public class MCFusionAgent {
    public static final String MOD_ID = "mcfusionagent";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MCFusionAgent(IEventBus modEventBus, ModContainer modContainer) {
        String version = modContainer.getModInfo().getVersion().toString();
        LOGGER.info("MCFusionAgent loading ({})", version);

        modContainer.registerConfig(ModConfig.Type.CLIENT, BridgeModConfig.CLIENT_SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, BridgeModConfig.SERVER_SPEC);

        BridgeLifecycle.configure(MOD_ID, version, MCFusionAgent::currentSide);

        NeoForge.EVENT_BUS.addListener(this::onServerStarting);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(this::onClientSetup);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(BridgeLifecycle::stop, "mcfusionagent-bridge-shutdown"));
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            GameRuntime.markClient();
            LOGGER.info("MCFusionAgent: starting HTTP bridge (client setup)");
            BridgeLifecycle.start();
        });
    }

    private void onServerStarting(ServerStartingEvent event) {
        // Singleplayer shares the client JVM — bridge already started from client config.
        if (FMLEnvironment.dist != Dist.DEDICATED_SERVER) {
            return;
        }
        GameRuntime.markServer();
        LOGGER.info("MCFusionAgent: starting HTTP bridge (dedicated server)");
        BridgeLifecycle.start();
    }

    private void onServerStarted(ServerStartedEvent event) {
        GameRuntime.markServer();
        RecipeIndex.invalidate();
    }

    private void onDatapackSync(OnDatapackSyncEvent event) {
        RecipeIndex.invalidate();
    }

    private void onServerStopping(ServerStoppingEvent event) {
        RecipeIndex.invalidate();
        GameRuntime.clearServer();
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            LOGGER.info("MCFusionAgent: stopping HTTP bridge (dedicated server stopping)");
            BridgeLifecycle.stop();
        }
    }

    /** Dedicated-server (and integrated) login: deliver pending bind-failure chat once. */
    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (FMLEnvironment.dist != Dist.DEDICATED_SERVER) {
            // Client chat is handled by ClientBridgeEvents to avoid double messages in singleplayer.
            return;
        }
        String notice = BridgeLifecycle.pollFailureNotice();
        if (notice != null) {
            event.getEntity().displayClientMessage(Component.literal(notice), false);
        }
    }

    private static String currentSide() {
        return switch (FMLEnvironment.dist) {
            case CLIENT -> "CLIENT";
            case DEDICATED_SERVER -> "SERVER";
        };
    }
}
