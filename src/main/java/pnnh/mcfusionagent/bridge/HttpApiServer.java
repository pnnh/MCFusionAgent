package pnnh.mcfusionagent.bridge;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import pnnh.mcfusionagent.bridge.mcp.McpHttpHandler;
import pnnh.mcfusionagent.icon.IconPaths;
import pnnh.mcfusionagent.icon.IconService;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;
import pnnh.mcfusionagent.rpc.RpcRequest;
import pnnh.mcfusionagent.rpc.RpcResponse;
import pnnh.mcfusionagent.rpc.RpcRouter;

/**
 * JDK {@link HttpServer} exposing health, JSON-RPC, and minimal MCP.
 */
public final class HttpApiServer {
    private static final Logger LOGGER = LoggerFactory.getLogger(HttpApiServer.class);

    private final BridgeConfig config;
    private final String token;
    private final String modId;
    private final String modVersion;
    private final RpcRouter router;
    private final Supplier<String> sideSupplier;
    private final McpHttpHandler mcpHandler;

    private HttpServer server;

    public HttpApiServer(
            BridgeConfig config,
            String token,
            String modId,
            String modVersion,
            RpcRouter router,
            Supplier<String> sideSupplier) {
        this.config = config;
        this.token = token;
        this.modId = modId;
        this.modVersion = modVersion;
        this.router = router;
        this.sideSupplier = sideSupplier;
        this.mcpHandler = new McpHttpHandler(token, modId, modVersion, this::capabilitiesPayload, sideSupplier);
    }

    public synchronized void start() throws IOException {
        if (server != null) {
            return;
        }
        config.validateLoopbackOnly();
        InetSocketAddress address = new InetSocketAddress(config.bindAddress(), config.port());
        HttpServer http = HttpServer.create(address, 0);
        http.createContext(BridgeConfig.HEALTH_PATH, this::handleHealth);
        http.createContext(BridgeConfig.RPC_PATH, this::handleRpc);
        http.createContext(BridgeConfig.MCP_PATH, mcpHandler::handle);
        http.createContext(BridgeConfig.ICON_CACHE_PATH, this::handleIconCache);
        http.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "mcfusionagent-http");
            t.setDaemon(true);
            return t;
        }));
        http.start();
        this.server = http;
        LOGGER.info("MCFusionAgent HTTP bridge listening on {}", config.baseUrl());
    }

    public synchronized void stop() {
        if (server == null) {
            return;
        }
        server.stop(0);
        server = null;
        LOGGER.info("MCFusionAgent HTTP bridge stopped");
    }

    public boolean isRunning() {
        return server != null;
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("ok", true);
        body.addProperty("modId", modId);
        body.addProperty("modVersion", modVersion);
        writeJson(exchange, 200, body.toString());
    }

    private void handleRpc(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        if (!AuthFilter.isAuthorized(exchange.getRequestHeaders().getFirst("Authorization"), token)) {
            drain(exchange);
            writeJson(exchange, 401, RpcResponse.error(null, ErrorCodes.UNAUTHORIZED,
                    "invalid or missing bearer token").toString());
            return;
        }
        JsonObject requestJson;
        try (InputStreamReader reader = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8)) {
            requestJson = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            writeJson(exchange, 400, RpcResponse.error(null, ErrorCodes.INVALID_REQUEST,
                    "invalid JSON body").toString());
            return;
        }
        RpcRequest request;
        try {
            request = RpcRequest.fromJson(requestJson);
        } catch (IllegalArgumentException e) {
            writeJson(exchange, 400, RpcResponse.error(null, ErrorCodes.INVALID_REQUEST,
                    e.getMessage()).toString());
            return;
        }
        JsonObject response = router.dispatch(request);
        writeJson(exchange, 200, response.toString());
    }

    private void handleIconCache(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())
                && !"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        String queryToken = queryParam(exchange.getRequestURI().getRawQuery(), "token");
        if (!AuthFilter.isAuthorizedHeaderOrQuery(
                exchange.getRequestHeaders().getFirst("Authorization"), queryToken, token)) {
            writeJson(exchange, 401, RpcResponse.error(null, ErrorCodes.UNAUTHORIZED,
                    "invalid or missing bearer token").toString());
            return;
        }

        Optional<String> itemId = IconPaths.itemIdFromRequestPath(exchange.getRequestURI().getPath());
        if (itemId.isEmpty()) {
            writeJson(exchange, 404, RpcResponse.error(null, ErrorCodes.ITEM_NOT_FOUND,
                    "invalid icon path").toString());
            return;
        }

        try {
            byte[] png = IconService.getPng(itemId.get());
            exchange.getResponseHeaders().set("Content-Type", "image/png");
            exchange.getResponseHeaders().set("Cache-Control", "public, max-age=86400");
            if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            exchange.sendResponseHeaders(200, png.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(png);
            }
        } catch (RpcException e) {
            int status = switch (e.code()) {
                case ErrorCodes.UNAUTHORIZED -> 401;
                case ErrorCodes.ITEM_NOT_FOUND -> 404;
                case ErrorCodes.JEI_UNAVAILABLE, ErrorCodes.JEI_NOT_READY, ErrorCodes.NOT_IMPLEMENTED,
                        ErrorCodes.CLIENT_RENDER_UNAVAILABLE, ErrorCodes.GAME_NOT_READY, ErrorCodes.RECIPES_NOT_READY -> 503;
                default -> 500;
            };
            writeJson(exchange, status, RpcResponse.error(null, e.code(), e.getMessage()).toString());
        } catch (Exception e) {
            LOGGER.warn("icon serve failed for {}: {}", itemId.get(), e.toString());
            writeJson(exchange, 500, RpcResponse.error(null, ErrorCodes.INTERNAL,
                    e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()).toString());
        }
    }

    private JsonObject capabilitiesPayload() {
        return pnnh.mcfusionagent.rpc.CapabilitiesHandler.buildLive(
                modId, modVersion, sideSupplier.get(), isRunning(), config);
    }

    static String queryParam(String rawQuery, String name) {
        if (rawQuery == null || rawQuery.isBlank() || name == null) {
            return null;
        }
        for (String part : rawQuery.split("&")) {
            int eq = part.indexOf('=');
            String key = eq < 0 ? part : part.substring(0, eq);
            String val = eq < 0 ? "" : part.substring(eq + 1);
            if (name.equals(URLDecoder.decode(key, StandardCharsets.UTF_8))) {
                return URLDecoder.decode(val, StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    public static void drain(HttpExchange exchange) {
        try (var in = exchange.getRequestBody()) {
            in.readAllBytes();
        } catch (IOException ignored) {
            // Best-effort drain so keep-alive connections stay framed.
        }
    }

    public static void writeJson(HttpExchange exchange, int status, String json) throws IOException {
        writeJson(exchange, status, json, false);
    }

    /**
     * MCP JSON uses chunked framing. Some Windows Web Shields rewrite {@code Content-Length}
     * on {@code /mcp} into unframed {@code Transfer-Encoding: chunked}.
     */
    public static void writeMcpJson(HttpExchange exchange, int status, String json) throws IOException {
        writeJson(exchange, status, json, true);
    }

    private static void writeJson(HttpExchange exchange, int status, String json, boolean chunked)
            throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, chunked ? 0 : bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
