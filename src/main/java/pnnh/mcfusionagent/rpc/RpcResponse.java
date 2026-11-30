package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

public final class RpcResponse {
    private RpcResponse() {}

    public static JsonObject success(JsonElement id, JsonElement result) {
        JsonObject out = new JsonObject();
        out.add("id", id == null ? JsonNull.INSTANCE : id);
        out.add("result", result);
        return out;
    }

    public static JsonObject error(JsonElement id, String code, String message) {
        return error(id, code, message, null);
    }

    public static JsonObject error(JsonElement id, String code, String message, JsonElement data) {
        JsonObject err = new JsonObject();
        err.addProperty("code", code);
        err.addProperty("message", message);
        if (data != null) {
            err.add("data", data);
        }
        JsonObject out = new JsonObject();
        out.add("id", id == null ? JsonNull.INSTANCE : id);
        out.add("error", err);
        return out;
    }
}
