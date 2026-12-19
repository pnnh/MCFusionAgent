package pnnh.mcfusionagent.rpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import pnnh.mcfusionagent.bridge.BridgeConfig;

class CapabilitiesHandlerTest {
    @Test
    void costUnavailableWhenCaAbsentAndNativeToolsIndependentOfJei() {
        JsonObject result = CapabilitiesHandler.build(
                "mcfusionagent", "0.1.0", "SERVER", true,
                new BridgeConfig("127.0.0.1", 25611),
                false, false, false, false, false,
                true, true, false, ErrorCodes.CLIENT_RENDER_UNAVAILABLE);
        assertFalse(result.getAsJsonObject("tools").getAsJsonObject("cost").get("available").getAsBoolean());
        assertEquals(
                ErrorCodes.CA_UNAVAILABLE,
                result.getAsJsonObject("tools").getAsJsonObject("cost").get("error").getAsString());
        assertTrue(result.getAsJsonObject("tools").getAsJsonObject("items").get("available").getAsBoolean());
        assertTrue(result.getAsJsonObject("tools").getAsJsonObject("recipes").get("available").getAsBoolean());
        assertEquals(
                ErrorCodes.JEI_UNAVAILABLE,
                result.getAsJsonObject("tools").getAsJsonObject("jei").get("error").getAsString());
        assertEquals(
                ErrorCodes.CLIENT_RENDER_UNAVAILABLE,
                result.getAsJsonObject("tools").getAsJsonObject("icons").get("error").getAsString());
    }

    @Test
    void recipesNotReadyWhenNativeDataMissing() {
        JsonObject result = CapabilitiesHandler.build(
                "mcfusionagent", "0.1.0", "CLIENT", true,
                new BridgeConfig("127.0.0.1", 25610),
                true, false, true, false, false,
                true, false, true, null);
        assertTrue(result.getAsJsonObject("tools").getAsJsonObject("items").get("available").getAsBoolean());
        assertFalse(result.getAsJsonObject("tools").getAsJsonObject("recipes").get("available").getAsBoolean());
        assertEquals(
                ErrorCodes.RECIPES_NOT_READY,
                result.getAsJsonObject("tools").getAsJsonObject("recipes").get("error").getAsString());
        assertEquals(
                ErrorCodes.JEI_NOT_READY,
                result.getAsJsonObject("tools").getAsJsonObject("jei").get("error").getAsString());
        assertEquals(
                ErrorCodes.CA_NOT_READY,
                result.getAsJsonObject("tools").getAsJsonObject("cost").get("error").getAsString());
    }

    @Test
    void nativeAndJeiAvailableWhenReady() {
        JsonObject result = CapabilitiesHandler.build(
                "mcfusionagent", "0.1.0", "CLIENT", true,
                new BridgeConfig("127.0.0.1", 25610),
                true, true, true, true, false,
                true, true, true, null);
        assertTrue(result.getAsJsonObject("tools").getAsJsonObject("items").get("available").getAsBoolean());
        assertTrue(result.getAsJsonObject("tools").getAsJsonObject("recipes").get("available").getAsBoolean());
        assertTrue(result.getAsJsonObject("tools").getAsJsonObject("jei").get("available").getAsBoolean());
        assertTrue(result.getAsJsonObject("tools").getAsJsonObject("cost").get("available").getAsBoolean());
        assertTrue(result.getAsJsonObject("tools").has("icons"));
    }
}
