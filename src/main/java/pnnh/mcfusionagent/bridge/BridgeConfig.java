package pnnh.mcfusionagent.bridge;

/**
 * Bridge bind address + port. Defaults: client {@value #DEFAULT_CLIENT_PORT}, server {@value #DEFAULT_SERVER_PORT}.
 * Prefer NeoForge toml ({@code mcfusionagent-client.toml} / {@code mcfusionagent-server.toml});
 * system properties {@link #PROP_PORT} / {@link #PROP_BIND} remain for unit tests / emergency override.
 */
public final class BridgeConfig {
    public static final int DEFAULT_CLIENT_PORT = 25610;
    public static final int DEFAULT_SERVER_PORT = 25611;
    /** @deprecated use {@link #DEFAULT_CLIENT_PORT} */
    @Deprecated
    public static final int DEFAULT_PORT = DEFAULT_CLIENT_PORT;
    public static final String DEFAULT_BIND = "127.0.0.1";

    public static final String PROP_PORT = "mcfusionagent.bridge.port";
    public static final String PROP_BIND = "mcfusionagent.bridge.bind";

    public static final String HEALTH_PATH = "/health";
    public static final String RPC_PATH = "/rpc";
    public static final String MCP_PATH = "/mcp";
    public static final String ICON_CACHE_PATH = "/iconscache";

    private final String bindAddress;
    private final int port;

    public BridgeConfig(String bindAddress, int port) {
        this.bindAddress = bindAddress;
        this.port = port;
    }

    /**
     * Test / emergency: build from system properties with client default port.
     * Production uses {@link pnnh.mcfusionagent.config.BridgeModConfig}.
     */
    public static BridgeConfig fromSystemProperties() {
        return fromSystemProperties(DEFAULT_CLIENT_PORT);
    }

    public static BridgeConfig fromSystemProperties(int defaultPort) {
        String bind = System.getProperty(PROP_BIND, DEFAULT_BIND);
        int port = defaultPort;
        String portProp = System.getProperty(PROP_PORT);
        if (portProp != null && !portProp.isBlank()) {
            port = Integer.parseInt(portProp.trim());
        }
        return new BridgeConfig(bind, port);
    }

    public String bindAddress() {
        return bindAddress;
    }

    public int port() {
        return port;
    }

    public String baseUrl() {
        return "http://" + bindAddress + ":" + port;
    }

    /** Reject non-loopback binds for this feature. */
    public void validateLoopbackOnly() {
        String b = bindAddress.toLowerCase();
        if (!(b.equals("127.0.0.1") || b.equals("localhost") || b.equals("::1"))) {
            throw new IllegalArgumentException(
                    "mcfusionagent bridge bind must be loopback in this feature, got: " + bindAddress);
        }
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("invalid bridge port: " + port);
        }
    }
}
