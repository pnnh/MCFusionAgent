package pnnh.mcfusionagent.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class DiscoveryFileTest {
    @TempDir
    Path temp;

    @Test
    void writeAndDeleteRoundTrip() throws Exception {
        Path file = temp.resolve("bridge.json");
        BridgeConfig config = new BridgeConfig("127.0.0.1", 25610);
        JsonObject doc = DiscoveryFile.buildDocument(config, "tok123", "mcfusionagent", "0.1.0", 42L);
        DiscoveryFile.write(file, doc);

        assertTrue(Files.exists(file));
        JsonObject loaded = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        assertEquals("http://127.0.0.1:25610", loaded.get("url").getAsString());
        assertEquals("/rpc", loaded.get("rpcPath").getAsString());
        assertEquals("/health", loaded.get("healthPath").getAsString());
        assertEquals("/mcp", loaded.get("mcpPath").getAsString());
        assertEquals("tok123", loaded.get("token").getAsString());
        assertEquals(42L, loaded.get("pid").getAsLong());

        DiscoveryFile.delete(file);
        assertFalse(Files.exists(file));
    }

    @Test
    void expandTilde() {
        assertEquals("x", DiscoveryFile.expandPath("~/x").getFileName().toString());
        assertEquals(DiscoveryFile.defaultClientPath(), DiscoveryFile.expandPath(DiscoveryFile.DEFAULT_CLIENT_PATH_HINT));
    }
}
