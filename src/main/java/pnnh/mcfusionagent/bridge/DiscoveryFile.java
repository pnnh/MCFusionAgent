package pnnh.mcfusionagent.bridge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

/**
 * Optional discovery JSON for external tools. Disabled by default in config.
 */
public final class DiscoveryFile {
    private static final Logger LOGGER = LoggerFactory.getLogger(DiscoveryFile.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final String DEFAULT_CLIENT_PATH_HINT = "~/.mcfusionagent/bridge-client.json";
    public static final String DEFAULT_SERVER_PATH_HINT = "~/.mcfusionagent/bridge-server.json";

    private DiscoveryFile() {}

    public static Path defaultClientPath() {
        return expandPath(DEFAULT_CLIENT_PATH_HINT);
    }

    public static Path defaultServerPath() {
        return expandPath(DEFAULT_SERVER_PATH_HINT);
    }

    /** @deprecated use {@link #defaultClientPath()} */
    @Deprecated
    public static Path defaultPath() {
        return defaultClientPath();
    }

    public static Path expandPath(String raw) {
        if (raw == null || raw.isBlank()) {
            return defaultClientPath();
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("~/") || trimmed.equals("~")) {
            String home = System.getProperty("user.home");
            if (trimmed.equals("~")) {
                return Path.of(home);
            }
            return Path.of(home, trimmed.substring(2));
        }
        return Path.of(trimmed);
    }

    public static JsonObject buildDocument(
            BridgeConfig config,
            String token,
            String modId,
            String modVersion,
            long pid) {
        JsonObject doc = new JsonObject();
        doc.addProperty("url", config.baseUrl());
        doc.addProperty("rpcPath", BridgeConfig.RPC_PATH);
        doc.addProperty("healthPath", BridgeConfig.HEALTH_PATH);
        doc.addProperty("mcpPath", BridgeConfig.MCP_PATH);
        doc.addProperty("token", token);
        doc.addProperty("modId", modId);
        doc.addProperty("modVersion", modVersion);
        doc.addProperty("pid", pid);
        doc.addProperty("startedAt", Instant.now().toString());
        return doc;
    }

    public static void write(Path path, JsonObject document) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        byte[] bytes = GSON.toJson(document).getBytes(StandardCharsets.UTF_8);
        Files.write(path, bytes);
        tryRestrictPermissions(path);
    }

    public static void delete(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            LOGGER.warn("Failed to delete discovery file {}: {}", path, e.toString());
        }
    }

    private static void tryRestrictPermissions(Path path) {
        try {
            Set<PosixFilePermission> perms = EnumSet.of(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(path, perms);
        } catch (UnsupportedOperationException e) {
            // non-POSIX
        } catch (IOException e) {
            LOGGER.warn("Could not restrict permissions on {}: {}", path, e.toString());
        }
    }
}
