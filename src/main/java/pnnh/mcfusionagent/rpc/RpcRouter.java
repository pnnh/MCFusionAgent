package pnnh.mcfusionagent.rpc;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Registers {@code fusion.*} methods and dispatches RPC requests.
 */
public final class RpcRouter {
    @FunctionalInterface
    public interface Handler extends Function<RpcRequest, JsonElement> {}

    private final Map<String, Handler> handlers = new ConcurrentHashMap<>();

    public void register(String method, Handler handler) {
        handlers.put(method, handler);
    }

    public JsonObject dispatch(RpcRequest request) {
        Handler handler = handlers.get(request.method());
        if (handler == null) {
            return RpcResponse.error(request.id(), ErrorCodes.METHOD_NOT_FOUND,
                    "unknown method: " + request.method());
        }
        try {
            JsonElement result = handler.apply(request);
            return RpcResponse.success(request.id(), result);
        } catch (RpcException e) {
            return RpcResponse.error(request.id(), e.code(), e.getMessage());
        } catch (Exception e) {
            return RpcResponse.error(request.id(), ErrorCodes.INTERNAL,
                    e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        } catch (Throwable t) {
            return RpcResponse.error(request.id(), ErrorCodes.INTERNAL,
                    t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
        }
    }

    public boolean has(String method) {
        return handlers.containsKey(method);
    }
}
