package pnnh.mcfusionagent.rpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import pnnh.mcfusionagent.bridge.BridgeConfig;

class RpcRouterTest {
    @Test
    void dispatchesCapabilities() {
        RpcRouter router = new RpcRouter();
        router.register(CapabilitiesHandler.METHOD, req -> CapabilitiesHandler.build(
                "mcfusionagent",
                "0.1.0",
                "CLIENT",
                true,
                new BridgeConfig("127.0.0.1", 25610),
                false,
                false,
                false,
                false,
                false,
                true,
                false,
                false,
                ErrorCodes.CLIENT_RENDER_UNAVAILABLE));

        RpcRequest request = new RpcRequest(CapabilitiesHandler.METHOD, new JsonObject(), new JsonPrimitive(1));
        JsonObject response = router.dispatch(request);
        assertTrue(response.has("result"));
        assertEquals(1, response.get("id").getAsInt());
        assertTrue(response.getAsJsonObject("result").getAsJsonObject("tools")
                .getAsJsonObject("status").get("available").getAsBoolean());
    }

    @Test
    void unknownMethod() {
        RpcRouter router = new RpcRouter();
        JsonObject response = router.dispatch(new RpcRequest("fusion.nope", new JsonObject(), new JsonPrimitive(2)));
        assertEquals(ErrorCodes.METHOD_NOT_FOUND, response.getAsJsonObject("error").get("code").getAsString());
    }

    @Test
    void rpcExceptionBecomesErrorEnvelope() {
        RpcRouter router = new RpcRouter();
        router.register("fusion.cost.get", req -> {
            throw new RpcException(ErrorCodes.CA_UNAVAILABLE, "missing");
        });
        JsonObject response = router.dispatch(new RpcRequest("fusion.cost.get", new JsonObject(), new JsonPrimitive(3)));
        assertEquals(ErrorCodes.CA_UNAVAILABLE, response.getAsJsonObject("error").get("code").getAsString());
    }
}
