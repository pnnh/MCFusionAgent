package pnnh.mcfusionagent.bridge;

import java.nio.file.Path;

/**
 * Resolved bridge settings for one process side (client or dedicated server).
 */
public record BridgeSettings(
        boolean enabled,
        String bindAddress,
        int port,
        boolean writeDiscoveryFile,
        Path discoveryFile,
        String configuredAuthToken) {

    public static BridgeSettings defaultsForClient() {
        return new BridgeSettings(
                true,
                BridgeConfig.DEFAULT_BIND,
                BridgeConfig.DEFAULT_CLIENT_PORT,
                false,
                DiscoveryFile.defaultClientPath(),
                "");
    }

    public static BridgeSettings defaultsForServer() {
        return new BridgeSettings(
                true,
                BridgeConfig.DEFAULT_BIND,
                BridgeConfig.DEFAULT_SERVER_PORT,
                false,
                DiscoveryFile.defaultServerPath(),
                "");
    }

    public BridgeConfig toBridgeConfig() {
        return new BridgeConfig(bindAddress, port);
    }

    /** Non-blank configured token, or null to generate a session token. */
    public String fixedTokenOrNull() {
        if (configuredAuthToken == null || configuredAuthToken.isBlank()) {
            return null;
        }
        return configuredAuthToken.trim();
    }
}
