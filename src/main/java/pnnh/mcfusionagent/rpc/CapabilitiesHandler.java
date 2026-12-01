package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonObject;

import pnnh.mcfusionagent.bridge.BridgeConfig;
import pnnh.mcfusionagent.compat.ModPresence;
import pnnh.mcfusionagent.compat.complexity.ComplexityAccess;
import pnnh.mcfusionagent.compat.jei.JeiFacade;
import pnnh.mcfusionagent.icon.IconService;

/**
 * Builds the {@code fusion.capabilities} / {@code fusion_get_status} payload.
 */
public final class CapabilitiesHandler {
    public static final String METHOD = "fusion.capabilities";
    public static final String MCP_TOOL = "fusion_get_status";

    private CapabilitiesHandler() {}

    public static JsonObject build(
            String modId,
            String modVersion,
            String side,
            boolean listening,
            BridgeConfig config,
            boolean jeiPresent,
            boolean jeiReady,
            boolean caPresent,
            boolean caReady,
            boolean mcpfabricPresent) {
        return build(
                modId,
                modVersion,
                side,
                listening,
                config,
                jeiPresent,
                jeiReady,
                caPresent,
                caReady,
                mcpfabricPresent,
                false,
                ErrorCodes.JEI_UNAVAILABLE);
    }

    public static JsonObject build(
            String modId,
            String modVersion,
            String side,
            boolean listening,
            BridgeConfig config,
            boolean jeiPresent,
            boolean jeiReady,
            boolean caPresent,
            boolean caReady,
            boolean mcpfabricPresent,
            boolean iconsAvailable,
            String iconsError) {
        JsonObject bridge = new JsonObject();
        bridge.addProperty("listening", listening);
        bridge.addProperty("port", config.port());
        bridge.addProperty("bind", config.bindAddress());

        JsonObject mods = new JsonObject();
        mods.addProperty("jei", jeiPresent);
        mods.addProperty("complexityanalyzer", caPresent);
        mods.addProperty("mcpfabric", mcpfabricPresent);

        JsonObject tools = new JsonObject();
        tools.add("status", tool(true, null));
        tools.add("items", jeiTool(jeiPresent, jeiReady));
        tools.add("recipes", jeiTool(jeiPresent, jeiReady));
        tools.add("cost", costTool(caPresent, caReady));
        tools.add("icons", iconsAvailable ? tool(true, null) : tool(false, iconsError));

        JsonObject result = new JsonObject();
        result.addProperty("modId", modId);
        result.addProperty("modVersion", modVersion);
        result.addProperty("side", side);
        result.add("bridge", bridge);
        result.add("mods", mods);
        result.add("tools", tools);
        return result;
    }

    public static JsonObject buildLive(
            String modId,
            String modVersion,
            String side,
            boolean listening,
            BridgeConfig config) {
        boolean jeiPresent = ModPresence.jei();
        boolean jeiReady = JeiFacade.isRuntimeReady();
        boolean caPresent = ModPresence.complexityAnalyzer();
        boolean caReady = caPresent && ComplexityAccess.isReady();
        boolean iconsAvailable = IconService.isAvailable();
        String iconsError = !IconService.settings().enabled()
                ? ErrorCodes.NOT_IMPLEMENTED
                : ErrorCodes.JEI_UNAVAILABLE;
        return build(
                modId,
                modVersion,
                side,
                listening,
                config,
                jeiPresent,
                jeiReady,
                caPresent,
                caReady,
                ModPresence.mcpfabric(),
                iconsAvailable,
                iconsError);
    }

    private static JsonObject jeiTool(boolean present, boolean ready) {
        if (!present) {
            return tool(false, ErrorCodes.JEI_UNAVAILABLE);
        }
        if (!ready) {
            return tool(false, ErrorCodes.JEI_NOT_READY);
        }
        return tool(true, null);
    }

    private static JsonObject costTool(boolean caPresent, boolean caReady) {
        if (!caPresent) {
            return tool(false, ErrorCodes.CA_UNAVAILABLE);
        }
        if (!caReady) {
            return tool(false, ErrorCodes.CA_NOT_READY);
        }
        return tool(true, null);
    }

    private static JsonObject tool(boolean available, String error) {
        JsonObject o = new JsonObject();
        o.addProperty("available", available);
        if (error != null) {
            o.addProperty("error", error);
        }
        return o;
    }
}
