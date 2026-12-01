package pnnh.mcfusionagent.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import pnnh.mcfusionagent.bridge.BridgeConfig;
import pnnh.mcfusionagent.bridge.BridgeSettings;
import pnnh.mcfusionagent.bridge.DiscoveryFile;
import pnnh.mcfusionagent.icon.IconCacheSettings;

/**
 * NeoForge client / server configs for the HTTP bridge.
 * Files: {@code mcfusionagent-client.toml}, {@code mcfusionagent-server.toml}.
 */
public final class BridgeModConfig {
    public static final Side CLIENT;
    public static final Side SERVER;
    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec SERVER_SPEC;

    static {
        ModConfigSpec.Builder clientBuilder = new ModConfigSpec.Builder();
        CLIENT = Side.define(
                clientBuilder,
                BridgeConfig.DEFAULT_CLIENT_PORT,
                DiscoveryFile.DEFAULT_CLIENT_PATH_HINT);
        CLIENT_SPEC = clientBuilder.build();

        ModConfigSpec.Builder serverBuilder = new ModConfigSpec.Builder();
        SERVER = Side.define(
                serverBuilder,
                BridgeConfig.DEFAULT_SERVER_PORT,
                DiscoveryFile.DEFAULT_SERVER_PATH_HINT);
        SERVER_SPEC = serverBuilder.build();
    }

    private BridgeModConfig() {}

    public static BridgeSettings resolveClient() {
        return CLIENT.resolve();
    }

    public static BridgeSettings resolveServer() {
        return SERVER.resolve();
    }

    public static final class Side {
        private final ModConfigSpec.BooleanValue enabled;
        private final ModConfigSpec.IntValue port;
        private final ModConfigSpec.ConfigValue<String> bind;
        private final ModConfigSpec.BooleanValue writeDiscoveryFile;
        private final ModConfigSpec.ConfigValue<String> discoveryFile;
        private final ModConfigSpec.ConfigValue<String> authToken;
        private final ModConfigSpec.BooleanValue iconsEnabled;
        private final ModConfigSpec.IntValue iconsMaxFiles;
        private final ModConfigSpec.LongValue iconsMaxBytes;
        private final ModConfigSpec.IntValue iconsSizePx;

        private Side(
                ModConfigSpec.BooleanValue enabled,
                ModConfigSpec.IntValue port,
                ModConfigSpec.ConfigValue<String> bind,
                ModConfigSpec.BooleanValue writeDiscoveryFile,
                ModConfigSpec.ConfigValue<String> discoveryFile,
                ModConfigSpec.ConfigValue<String> authToken,
                ModConfigSpec.BooleanValue iconsEnabled,
                ModConfigSpec.IntValue iconsMaxFiles,
                ModConfigSpec.LongValue iconsMaxBytes,
                ModConfigSpec.IntValue iconsSizePx) {
            this.enabled = enabled;
            this.port = port;
            this.bind = bind;
            this.writeDiscoveryFile = writeDiscoveryFile;
            this.discoveryFile = discoveryFile;
            this.authToken = authToken;
            this.iconsEnabled = iconsEnabled;
            this.iconsMaxFiles = iconsMaxFiles;
            this.iconsMaxBytes = iconsMaxBytes;
            this.iconsSizePx = iconsSizePx;
        }

        static Side define(ModConfigSpec.Builder builder, int defaultPort, String defaultDiscoveryHint) {
            builder.comment(
                            "HTTP/MCP bridge that exposes fusion.* queries to tools on this machine.",
                            "Client default port is 25610; dedicated server default is 25611 so both can run on one PC.",
                            "Singleplayer (one JVM) uses the CLIENT config only — one listener.",
                            "Bind failures never block game startup; check latest.log and the in-game chat notice.")
                    .push("bridge");

            ModConfigSpec.BooleanValue enabled = builder
                    .comment("If false, the bridge does not listen. Default: true.")
                    .define("enabled", true);

            ModConfigSpec.IntValue port = builder
                    .comment(
                            "TCP port to listen on (loopback only).",
                            "Suggested: keep client=25610 and server=25611 unless you know you need another free port.")
                    .defineInRange("port", defaultPort, 1, 65535);

            ModConfigSpec.ConfigValue<String> bind = builder
                    .comment(
                            "Bind address. Must stay loopback for this release (127.0.0.1, localhost, or ::1).",
                            "Do not use 0.0.0.0 — remote access is out of scope.")
                    .define("bind", BridgeConfig.DEFAULT_BIND);

            ModConfigSpec.BooleanValue writeDiscovery = builder
                    .comment(
                            "Write a discovery JSON file (url + token) for external tools.",
                            "Default false — this mod does not ship a companion Node server; prefer authToken + known port.",
                            "Enable only if a tool you use reads the file. Use different paths for client vs server.")
                    .define("writeDiscoveryFile", false);

            ModConfigSpec.ConfigValue<String> discoveryFile = builder
                    .comment(
                            "Discovery file path when writeDiscoveryFile is true. ~ expands to the user home.",
                            "Defaults differ per side to avoid clobbering when client and dedicated server both run.")
                    .define("discoveryFile", defaultDiscoveryHint);

            ModConfigSpec.ConfigValue<String> authToken = builder
                    .comment(
                            "Bearer token for /rpc, /mcp, and /iconscache. Leave empty to generate a random token each launch",
                            "(printed once at INFO in latest.log). Set a fixed value for scripts that cannot read logs.")
                    .define("authToken", "");

            builder.push("icons");
            ModConfigSpec.BooleanValue iconsEnabled = builder
                    .comment(
                            "Serve lazy PNG item icons at GET /iconscache/... and include iconUrl on items.list/get.",
                            "Rendering requires the client process (OpenGL). Dedicated server will report icons unavailable.")
                    .define("enabled", true);
            ModConfigSpec.IntValue iconsMaxFiles = builder
                    .comment("Max cached PNG files (LRU).")
                    .defineInRange("maxFiles", IconCacheSettings.DEFAULT_MAX_FILES, 1, 100_000);
            ModConfigSpec.LongValue iconsMaxBytes = builder
                    .comment("Max total cache size in bytes (LRU). Default 128 MiB.")
                    .defineInRange("maxBytes", IconCacheSettings.DEFAULT_MAX_BYTES, 1024L, 8L * 1024 * 1024 * 1024);
            ModConfigSpec.IntValue iconsSizePx = builder
                    .comment("Rendered icon edge length in pixels (16–256).")
                    .defineInRange("sizePx", IconCacheSettings.DEFAULT_SIZE_PX, 16, 256);
            builder.pop();

            builder.pop();
            return new Side(
                    enabled,
                    port,
                    bind,
                    writeDiscovery,
                    discoveryFile,
                    authToken,
                    iconsEnabled,
                    iconsMaxFiles,
                    iconsMaxBytes,
                    iconsSizePx);
        }

        public BridgeSettings resolve() {
            IconCacheSettings icons = new IconCacheSettings(
                    iconsEnabled.get(),
                    iconsMaxFiles.get(),
                    iconsMaxBytes.get(),
                    iconsSizePx.get());
            return new BridgeSettings(
                    enabled.get(),
                    bind.get(),
                    port.get(),
                    writeDiscoveryFile.get(),
                    DiscoveryFile.expandPath(discoveryFile.get()),
                    authToken.get(),
                    icons.normalized());
        }
    }
}
