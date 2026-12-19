package pnnh.mcfusionagent.bridge.mcp;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;

import pnnh.mcfusionagent.bridge.AuthFilter;
import pnnh.mcfusionagent.bridge.HttpApiServer;
import pnnh.mcfusionagent.rpc.CapabilitiesHandler;
import pnnh.mcfusionagent.rpc.CostHandlers;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.ItemHandlers;
import pnnh.mcfusionagent.rpc.JeiEnhanceHandlers;
import pnnh.mcfusionagent.rpc.RecipeHandlers;
import pnnh.mcfusionagent.rpc.RpcException;
import pnnh.mcfusionagent.rpc.RpcRequest;

/**
 * Minimal MCP-over-HTTP JSON-RPC endpoint (initialize / tools/list / tools/call).
 * Auth: {@code Authorization: Bearer} or {@code ?token=}.
 */
public final class McpHttpHandler {
    private final String token;
    private final String modId;
    private final String modVersion;
    private final Supplier<JsonObject> capabilities;
    private final Supplier<String> sideSupplier;

    public McpHttpHandler(
            String token,
            String modId,
            String modVersion,
            Supplier<JsonObject> capabilities,
            Supplier<String> sideSupplier) {
        this.token = token;
        this.modId = modId;
        this.modVersion = modVersion;
        this.capabilities = capabilities;
        this.sideSupplier = sideSupplier;
    }

    public void handle(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        String queryToken = queryParam(exchange.getRequestURI(), "token");
        if (!AuthFilter.isAuthorizedHeaderOrQuery(
                exchange.getRequestHeaders().getFirst("Authorization"), queryToken, token)) {
            HttpApiServer.drain(exchange);
            JsonObject err = errorResponse(null, -32001, ErrorCodes.UNAUTHORIZED);
            HttpApiServer.writeMcpJson(exchange, 401, err.toString());
            return;
        }

        JsonElement root;
        try (InputStreamReader reader = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8)) {
            root = JsonParser.parseReader(reader);
        } catch (Exception e) {
            HttpApiServer.writeMcpJson(exchange, 400, errorResponse(null, -32700, "parse error").toString());
            return;
        }

        if (root.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement el : root.getAsJsonArray()) {
                if (el.isJsonObject()) {
                    JsonObject resp = dispatchOne(el.getAsJsonObject());
                    if (resp != null) {
                        out.add(resp);
                    }
                }
            }
            HttpApiServer.writeMcpJson(exchange, 200, out.toString());
            return;
        }

        if (!root.isJsonObject()) {
            HttpApiServer.writeMcpJson(exchange, 400, errorResponse(null, -32600, "invalid request").toString());
            return;
        }

        JsonObject resp = dispatchOne(root.getAsJsonObject());
        if (resp == null) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }
        HttpApiServer.writeMcpJson(exchange, 200, resp.toString());
    }

    private JsonObject dispatchOne(JsonObject request) {
        JsonElement id = request.has("id") ? request.get("id") : null;
        boolean isNotification = !request.has("id");
        String method = request.has("method") && request.get("method").isJsonPrimitive()
                ? request.get("method").getAsString()
                : null;
        if (method == null) {
            return isNotification ? null : errorResponse(id, -32600, "missing method");
        }

        return switch (method) {
            case "initialize" -> {
                JsonObject result = new JsonObject();
                result.addProperty("protocolVersion", "2024-11-05");
                JsonObject caps = new JsonObject();
                caps.add("tools", new JsonObject());
                result.add("capabilities", caps);
                JsonObject info = new JsonObject();
                info.addProperty("name", modId);
                info.addProperty("version", modVersion);
                result.add("serverInfo", info);
                yield success(id, result);
            }
            case "notifications/initialized", "initialized" -> null;
            case "tools/list" -> success(id, toolsListResult());
            case "tools/call" -> callTool(id, request);
            case "ping" -> success(id, new JsonObject());
            default -> isNotification ? null : errorResponse(id, -32601, "method not found: " + method);
        };
    }

    private JsonObject toolsListResult() {
        JsonArray tools = new JsonArray();
        tools.add(tool(CapabilitiesHandler.MCP_TOOL, "Capability / status report (same as fusion.capabilities)", emptyObjectSchema()));
        tools.add(tool(CostHandlers.MCP_STATUS, "Complexity Analyzer readiness status", emptyObjectSchema()));
        tools.add(tool(CostHandlers.MCP_GET, "Item complexity score + tier", itemSchema(true)));
        tools.add(tool(ItemHandlers.MCP_LIST, "Paginated native item list", listSchema()));
        tools.add(tool(ItemHandlers.MCP_GET, "Native item detail with tags", itemSchema(true)));
        tools.add(tool(RecipeHandlers.MCP_LIST, "Native recipes producing an item", itemSchema(true)));
        tools.add(tool(RecipeHandlers.MCP_GET, "Native recipe detail", recipeGetSchema()));
        tools.add(tool(JeiEnhanceHandlers.MCP_STATUS, "Optional JEI enhancement readiness", emptyObjectSchema()));
        tools.add(tool(JeiEnhanceHandlers.MCP_LIST, "Optional JEI recipes producing an item", itemSchema(true)));
        JsonObject result = new JsonObject();
        result.add("tools", tools);
        return result;
    }

    private JsonObject callTool(JsonElement id, JsonObject request) {
        JsonObject params = request.has("params") && request.get("params").isJsonObject()
                ? request.getAsJsonObject("params")
                : new JsonObject();
        String name = params.has("name") ? params.get("name").getAsString() : "";
        JsonObject arguments = new JsonObject();
        if (params.has("arguments") && params.get("arguments").isJsonObject()) {
            arguments = params.getAsJsonObject("arguments");
        }
        try {
            JsonElement payload = switch (name) {
                case CapabilitiesHandler.MCP_TOOL -> capabilities.get();
                case CostHandlers.MCP_STATUS -> CostHandlers.status(sideSupplier.get());
                case CostHandlers.MCP_GET -> CostHandlers.get(new RpcRequest(CostHandlers.METHOD_GET, arguments, id));
                case ItemHandlers.MCP_LIST -> ItemHandlers.handleList(new RpcRequest(ItemHandlers.METHOD_LIST, arguments, id));
                case ItemHandlers.MCP_GET -> ItemHandlers.handleGet(new RpcRequest(ItemHandlers.METHOD_GET, arguments, id));
                case RecipeHandlers.MCP_LIST -> RecipeHandlers.handleList(new RpcRequest(RecipeHandlers.METHOD_LIST, arguments, id));
                case RecipeHandlers.MCP_GET -> RecipeHandlers.handleGet(new RpcRequest(RecipeHandlers.METHOD_GET, arguments, id));
                case JeiEnhanceHandlers.MCP_STATUS -> JeiEnhanceHandlers.handleStatus(new RpcRequest(JeiEnhanceHandlers.METHOD_STATUS, arguments, id));
                case JeiEnhanceHandlers.MCP_LIST -> JeiEnhanceHandlers.handleList(new RpcRequest(JeiEnhanceHandlers.METHOD_LIST, arguments, id));
                default -> throw new RpcException(ErrorCodes.METHOD_NOT_FOUND, "unknown tool: " + name);
            };
            JsonObject obj = payload.isJsonObject() ? payload.getAsJsonObject() : new JsonObject();
            if (!payload.isJsonObject()) {
                obj.add("value", payload);
            }
            return toolCallSuccess(id, obj, false);
        } catch (RpcException e) {
            JsonObject errPayload = new JsonObject();
            errPayload.addProperty("code", e.code());
            errPayload.addProperty("message", e.getMessage());
            return toolCallSuccess(id, errPayload, true);
        }
    }

    private static JsonObject itemSchema(boolean requiredItem) {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        JsonObject props = new JsonObject();
        JsonObject item = new JsonObject();
        item.addProperty("type", "string");
        item.addProperty("description", "Item registry id, e.g. minecraft:diamond");
        props.add("item", item);
        schema.add("properties", props);
        if (requiredItem) {
            JsonArray required = new JsonArray();
            required.add("item");
            schema.add("required", required);
        }
        return schema;
    }

    private static JsonObject listSchema() {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        JsonObject props = new JsonObject();
        props.add("query", stringProp("Search text"));
        props.add("namespace", stringProp("Mod namespace filter"));
        props.add("tag", stringProp("Item tag id filter"));
        props.add("page", intProp("0-based page"));
        props.add("pageSize", intProp("Page size (default 64, max 256)"));
        schema.add("properties", props);
        return schema;
    }

    private static JsonObject recipeGetSchema() {
        JsonObject schema = itemSchema(true);
        schema.getAsJsonObject("properties").add("recipeId", stringProp("Recipe id from listForResult"));
        schema.getAsJsonArray("required").add("recipeId");
        return schema;
    }

    private static JsonObject stringProp(String description) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "string");
        o.addProperty("description", description);
        return o;
    }

    private static JsonObject intProp(String description) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "integer");
        o.addProperty("description", description);
        return o;
    }

    private static JsonObject toolCallSuccess(JsonElement id, JsonObject payload, boolean isError) {
        JsonObject contentItem = new JsonObject();
        contentItem.addProperty("type", "text");
        contentItem.addProperty("text", payload.toString());
        JsonArray content = new JsonArray();
        content.add(contentItem);
        JsonObject result = new JsonObject();
        result.add("content", content);
        result.addProperty("isError", isError);
        return success(id, result);
    }

    private static JsonObject tool(String name, String description, JsonObject inputSchema) {
        JsonObject tool = new JsonObject();
        tool.addProperty("name", name);
        tool.addProperty("description", description);
        tool.add("inputSchema", inputSchema);
        return tool;
    }

    private static JsonObject emptyObjectSchema() {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        schema.add("properties", new JsonObject());
        return schema;
    }

    private static JsonObject success(JsonElement id, JsonObject result) {
        JsonObject out = new JsonObject();
        out.addProperty("jsonrpc", "2.0");
        if (id != null) {
            out.add("id", id);
        }
        out.add("result", result);
        return out;
    }

    private static JsonObject errorResponse(JsonElement id, int code, String message) {
        JsonObject err = new JsonObject();
        err.addProperty("code", code);
        err.addProperty("message", message);
        JsonObject out = new JsonObject();
        out.addProperty("jsonrpc", "2.0");
        if (id != null) {
            out.add("id", id);
        } else {
            out.add("id", null);
        }
        out.add("error", err);
        return out;
    }

    private static String queryParam(URI uri, String key) {
        String q = uri.getRawQuery();
        if (q == null || q.isEmpty()) {
            return null;
        }
        for (String part : q.split("&")) {
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String k = part.substring(0, eq);
            if (key.equals(k)) {
                return java.net.URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
