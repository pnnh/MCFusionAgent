package pnnh.mcfusionagent.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Binds a real loopback port to verify start success / port-busy failure without Minecraft.
 */
class BridgeLifecycleBindTest {
    @TempDir
    Path temp;

    @AfterEach
    void tearDown() {
        BridgeLifecycle.stop();
        BridgeLifecycle.setSettingsForTest(null);
        BridgeLifecycle.pollFailureNotice();
        System.clearProperty(BridgeConfig.PROP_PORT);
        System.clearProperty(BridgeConfig.PROP_BIND);
    }

    @Test
    void startHealthAndStopRemovesDiscoveryWhenEnabled() throws Exception {
        int port = freePort();
        Path discovery = temp.resolve("bridge.json");
        BridgeLifecycle.setSettingsForTest(new BridgeSettings(
                true, "127.0.0.1", port, true, discovery, "test-token-fixed"));
        BridgeLifecycle.configure("mcfusionagent", "0.1.0-test", () -> "CLIENT");

        BridgeLifecycle.start();
        assertEquals(BridgeLifecycle.State.LISTENING, BridgeLifecycle.state());
        assertTrue(Files.exists(discovery));
        assertEquals("test-token-fixed", BridgeLifecycle.token());

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        HttpResponse<String> health = client.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/health"))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, health.statusCode());
        assertTrue(health.body().contains("\"ok\":true") || health.body().contains("\"ok\": true"));

        String token = BridgeLifecycle.token();
        HttpResponse<String> rpc = client.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/rpc"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Authorization", "Bearer " + token)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"method\":\"fusion.capabilities\",\"params\":{},\"id\":1}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, rpc.statusCode());
        assertTrue(rpc.body().contains("fusion") || rpc.body().contains("status"));

        HttpResponse<String> unauthorized = client.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/rpc"))
                        .header("Authorization", "Bearer wrong")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"method\":\"fusion.capabilities\",\"id\":1}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(401, unauthorized.statusCode());

        HttpResponse<String> mcp = client.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Authorization", "Bearer " + token)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, mcp.statusCode());
        assertTrue(mcp.body().contains("fusion_get_status"));
        assertTrue(mcp.body().contains("fusion_list_items"));
        assertTrue(mcp.body().contains("fusion_jei_status"));

        BridgeLifecycle.stop();
        assertEquals(BridgeLifecycle.State.STOPPED, BridgeLifecycle.state());
        assertFalse(Files.exists(discovery));
    }

    @Test
    void discoveryDisabledDoesNotWriteFile() throws Exception {
        int port = freePort();
        Path discovery = temp.resolve("should-not-exist.json");
        BridgeLifecycle.setSettingsForTest(new BridgeSettings(
                true, "127.0.0.1", port, false, discovery, ""));
        BridgeLifecycle.configure("mcfusionagent", "0.1.0-test", () -> "CLIENT");

        BridgeLifecycle.start();
        assertEquals(BridgeLifecycle.State.LISTENING, BridgeLifecycle.state());
        assertFalse(Files.exists(discovery));
        assertNotNull(BridgeLifecycle.token());
        assertNull(BridgeLifecycle.pollFailureNotice());
    }

    @Test
    void disabledKeepsStopped() throws Exception {
        int port = freePort();
        Path discovery = temp.resolve("bridge.json");
        BridgeLifecycle.setSettingsForTest(new BridgeSettings(
                false, "127.0.0.1", port, true, discovery, ""));
        BridgeLifecycle.configure("mcfusionagent", "0.1.0-test", () -> "CLIENT");

        BridgeLifecycle.start();
        assertEquals(BridgeLifecycle.State.STOPPED, BridgeLifecycle.state());
        assertFalse(Files.exists(discovery));
    }

    @Test
    void portBusyKeepsStoppedAndSetsFailureNotice() throws Exception {
        int port = freePort();
        try (ServerSocket blocker = new ServerSocket()) {
            blocker.setReuseAddress(true);
            blocker.bind(new InetSocketAddress("127.0.0.1", port));

            Path discovery = temp.resolve("bridge.json");
            BridgeLifecycle.setSettingsForTest(new BridgeSettings(
                    true, "127.0.0.1", port, true, discovery, ""));
            BridgeLifecycle.configure("mcfusionagent", "0.1.0-test", () -> "SERVER");

            BridgeLifecycle.start();
            assertEquals(BridgeLifecycle.State.STOPPED, BridgeLifecycle.state());
            assertFalse(Files.exists(discovery));
            String notice = BridgeLifecycle.pollFailureNotice();
            assertNotNull(notice);
            assertTrue(notice.contains("256") || notice.contains(Integer.toString(port)));
            assertTrue(notice.contains("mcfusionagent-server.toml"));
        }
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0, 0, java.net.InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        }
    }
}
