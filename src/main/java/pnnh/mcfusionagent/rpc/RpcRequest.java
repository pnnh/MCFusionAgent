package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class RpcRequest {
    private final String method;
    private final JsonObject params;
    private final JsonElement id;

    public RpcRequest(String method, JsonObject params, JsonElement id) {
        this.method = method;
        this.params = params == null ? new JsonObject() : params;
        this.id = id;
    }

    public String method() {
        return method;
    }

    public JsonObject params() {
        return params;
    }

    public JsonElement id() {
        return id;
    }

    public static RpcRequest fromJson(JsonObject json) {
        if (json == null || !json.has("method") || !json.get("method").isJsonPrimitive()) {
            throw new IllegalArgumentException("missing method");
        }
        String method = json.get("method").getAsString();
        JsonObject params = new JsonObject();
        if (json.has("params") && json.get("params").isJsonObject()) {
            params = json.getAsJsonObject("params");
        }
        JsonElement id = json.has("id") ? json.get("id") : null;
        return new RpcRequest(method, params, id);
    }
}
