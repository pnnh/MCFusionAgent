package pnnh.mcfusionagent.bridge;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.JsonObject;

import pnnh.mcfusionagent.icon.IconService;
import pnnh.mcfusionagent.rpc.CapabilitiesHandler;
import pnnh.mcfusionagent.rpc.CostHandlers;
import pnnh.mcfusionagent.rpc.ItemHandlers;
import pnnh.mcfusionagent.rpc.JeiEnhanceHandlers;
import pnnh.mcfusionagent.rpc.RecipeHandlers;
import pnnh.mcfusionagent.rpc.RpcRouter;

/**
 * Idempotent start/stop for the HTTP bridge and optional discovery file.
 */
public final class BridgeLifecycle {
    private static final Logger LOGGER = LoggerFactory.getLogger(BridgeLifecycle.class);

    public enum State {
        STOPPED,
        LISTENING
    }

    private static final Object LOCK = new Object();
    private static State state = State.STOPPED;
    private static String token;
    private static BridgeConfig config;
    private static BridgeSettings settings;
    private static HttpApiServer server;
    private static Path activeDiscoveryPath;
    private static boolean discoveryWritten;
    private static String pendingFailureNotice;
    private static String modId = "mcfusionagent";
    private static String modVersion = "0.0.0";
    private static Supplier<String> sideSupplier = () -> "COMMON";
    private static Supplier<BridgeSettings> settingsOverride;
    private static final RpcRouter ROUTER = new RpcRouter();
    private static boolean handlersRegistered;

    private BridgeLifecycle() {}

    public static void configure(String id, String version, Supplier<String> side) {
        synchronized (LOCK) {
            modId = id;
            modVersion = version;
            sideSupplier = side;
            ensureHandlers();
        }
    }

    /** Unit tests: inject settings (skips ModConfig). */
    public static void setSettingsForTest(BridgeSettings value) {
        synchronized (LOCK) {
            settingsOverride = value == null ? null : () -> value;
        }
    }

    /** @deprecated use {@link #setSettingsForTest(BridgeSettings)} */
    @Deprecated
    public static void setDiscoveryPathForTest(Path path) {
        synchronized (LOCK) {
            BridgeSettings base = settingsOverride != null
                    ? settingsOverride.get()
                    : BridgeSettings.defaultsForClient();
            settingsOverride = () -> new BridgeSettings(
                    base.enabled(),
                    base.bindAddress(),
                    base.port(),
                    true,
                    path,
                    base.configuredAuthToken(),
                    base.icons());
        }
    }

    public static State state() {
        synchronized (LOCK) {
            return state;
        }
    }

    public static String token() {
        synchronized (LOCK) {
            return token;
        }
    }

    public static BridgeConfig config() {
        synchronized (LOCK) {
            return config;
        }
    }

    public static RpcRouter router() {
        return ROUTER;
    }

    /**
     * Returns and clears a one-shot chat notice after bind failure (or null).
     */
    public static String pollFailureNotice() {
        synchronized (LOCK) {
            String msg = pendingFailureNotice;
            pendingFailureNotice = null;
            return msg;
        }
    }

    public static void start() {
        synchronized (LOCK) {
            if (state == State.LISTENING) {
                return;
            }
            ensureHandlers();
            BridgeSettings resolved = resolveSettings();
            settings = resolved;
            if (!resolved.enabled()) {
                LOGGER.info("MCFusionAgent bridge disabled in config (side={})", sideSupplier.get());
                state = State.STOPPED;
                return;
            }
            BridgeConfig cfg = resolved.toBridgeConfig();
            try {
                cfg.validateLoopbackOnly();
            } catch (IllegalArgumentException e) {
                LOGGER.error("MCFusionAgent bridge config invalid: {}", e.getMessage());
                rememberFailure(cfg, e.getMessage());
                state = State.STOPPED;
                return;
            }

            String newToken = resolved.fixedTokenOrNull();
            if (newToken == null) {
                newToken = UUID.randomUUID().toString().replace("-", "");
                LOGGER.info(
                        "MCFusionAgent bridge auth token (session): {} — set bridge.authToken in config to fix it",
                        newToken);
            }

            IconService.configure(resolved.icons(), null);
            HttpApiServer http = new HttpApiServer(cfg, newToken, modId, modVersion, ROUTER, sideSupplier);
            try {
                http.start();
            } catch (IOException e) {
                LOGGER.error(
                        "MCFusionAgent bridge failed to bind {}:{} — {}. Game continues without the bridge.",
                        cfg.bindAddress(),
                        cfg.port(),
                        e.toString());
                rememberFailure(cfg, e.getMessage() == null ? e.toString() : e.getMessage());
                state = State.STOPPED;
                token = null;
                config = null;
                server = null;
                return;
            }

            server = http;
            config = cfg;
            token = newToken;
            state = State.LISTENING;
            pendingFailureNotice = null;

            if (resolved.writeDiscoveryFile()) {
                Path path = resolved.discoveryFile();
                activeDiscoveryPath = path;
                try {
                    JsonObject doc = DiscoveryFile.buildDocument(cfg, newToken, modId, modVersion, currentPid());
                    DiscoveryFile.write(path, doc);
                    discoveryWritten = true;
                } catch (IOException e) {
                    LOGGER.warn(
                            "MCFusionAgent bridge is listening but discovery file write failed ({}): {}",
                            path,
                            e.toString());
                    discoveryWritten = false;
                }
            } else {
                activeDiscoveryPath = null;
                discoveryWritten = false;
            }
        }
    }

    public static void stop() {
        synchronized (LOCK) {
            if (server != null) {
                server.stop();
                server = null;
            }
            if (discoveryWritten && activeDiscoveryPath != null) {
                DiscoveryFile.delete(activeDiscoveryPath);
            }
            discoveryWritten = false;
            activeDiscoveryPath = null;
            token = null;
            config = null;
            settings = null;
            IconService.shutdown();
            state = State.STOPPED;
        }
    }

    private static void rememberFailure(BridgeConfig cfg, String detail) {
        String toml = "SERVER".equalsIgnoreCase(sideSupplier.get())
                ? "mcfusionagent-server.toml"
                : "mcfusionagent-client.toml";
        pendingFailureNotice = "[MCFusionAgent] HTTP bridge failed to bind "
                + cfg.bindAddress() + ":" + cfg.port()
                + " (" + detail + "). Game continues; fix config/" + toml + " or free the port.";
    }

    private static BridgeSettings resolveSettings() {
        if (settingsOverride != null) {
            return applySystemPropertyOverrides(settingsOverride.get());
        }
        BridgeSettings fromConfig;
        try {
            Class<?> type = Class.forName("pnnh.mcfusionagent.config.BridgeModConfig");
            boolean server = "SERVER".equalsIgnoreCase(sideSupplier.get());
            fromConfig = (BridgeSettings) type
                    .getMethod(server ? "resolveServer" : "resolveClient")
                    .invoke(null);
        } catch (Throwable t) {
            LOGGER.warn("MCFusionAgent: ModConfig unavailable ({}), using side defaults", t.toString());
            fromConfig = "SERVER".equalsIgnoreCase(sideSupplier.get())
                    ? BridgeSettings.defaultsForServer()
                    : BridgeSettings.defaultsForClient();
        }
        return applySystemPropertyOverrides(fromConfig);
    }

    /** System properties override port/bind for tests and emergency use. */
    private static BridgeSettings applySystemPropertyOverrides(BridgeSettings base) {
        String bind = System.getProperty(BridgeConfig.PROP_BIND, base.bindAddress());
        int port = base.port();
        String portProp = System.getProperty(BridgeConfig.PROP_PORT);
        if (portProp != null && !portProp.isBlank()) {
            port = Integer.parseInt(portProp.trim());
        }
        if (bind.equals(base.bindAddress()) && port == base.port()) {
            return base;
        }
        return new BridgeSettings(
                base.enabled(),
                bind,
                port,
                base.writeDiscoveryFile(),
                base.discoveryFile(),
                base.configuredAuthToken(),
                base.icons());
    }

    private static void ensureHandlers() {
        if (handlersRegistered) {
            return;
        }
        ROUTER.register(CapabilitiesHandler.METHOD, req -> {
            BridgeConfig cfg = config != null
                    ? config
                    : (settings != null ? settings.toBridgeConfig() : BridgeConfig.fromSystemProperties());
            boolean listening = state == State.LISTENING;
            return CapabilitiesHandler.buildLive(modId, modVersion, sideSupplier.get(), listening, cfg);
        });
        ROUTER.register(CostHandlers.METHOD_STATUS, req -> CostHandlers.handleStatus(req, sideSupplier.get()));
        ROUTER.register(CostHandlers.METHOD_GET, CostHandlers::handleGet);
        ROUTER.register(ItemHandlers.METHOD_LIST, ItemHandlers::handleList);
        ROUTER.register(ItemHandlers.METHOD_GET, ItemHandlers::handleGet);
        ROUTER.register(RecipeHandlers.METHOD_LIST, RecipeHandlers::handleList);
        ROUTER.register(RecipeHandlers.METHOD_GET, RecipeHandlers::handleGet);
        ROUTER.register(JeiEnhanceHandlers.METHOD_STATUS, JeiEnhanceHandlers::handleStatus);
        ROUTER.register(JeiEnhanceHandlers.METHOD_LIST, JeiEnhanceHandlers::handleList);
        handlersRegistered = true;
    }

    private static long currentPid() {
        try {
            String name = ManagementFactory.getRuntimeMXBean().getName();
            int at = name.indexOf('@');
            if (at > 0) {
                return Long.parseLong(name.substring(0, at));
            }
        } catch (Exception ignored) {
        }
        return ProcessHandle.current().pid();
    }
}
