package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonObject;

import pnnh.mcfusionagent.bridge.BridgeConfig;
import pnnh.mcfusionagent.compat.ModPresence;
import pnnh.mcfusionagent.compat.complexity.ComplexityAccess;
import pnnh.mcfusionagent.compat.jei.JeiFacade;
import pnnh.mcfusionagent.icon.IconService;
import pnnh.mcfusionagent.query.NativeItemQueries;
import pnnh.mcfusionagent.query.NativeRecipeQueries;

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
                false,
                false,
                ErrorCodes.CLIENT_RENDER_UNAVAILABLE);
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
                true,
                true,
                iconsAvailable,
                iconsError);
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
            boolean itemsReady,
            boolean recipesReady,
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
        tools.add("items", itemsReady ? tool(true, null) : tool(false, ErrorCodes.GAME_NOT_READY));
        tools.add("recipes", recipesReady ? tool(true, null) : tool(false, ErrorCodes.RECIPES_NOT_READY));
        tools.add("jei", jeiTool(jeiPresent, jeiReady));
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
        boolean jeiPresent = false;
        boolean jeiReady = false;
        boolean caPresent = false;
        boolean caReady = false;
        boolean itemsReady = false;
        boolean recipesReady = false;
        boolean iconsAvailable = false;
        boolean mcpfabricPresent = false;
        try {
            jeiPresent = ModPresence.jei();
            jeiReady = JeiFacade.isRuntimeReady();
            caPresent = ModPresence.complexityAnalyzer();
            caReady = caPresent && ComplexityAccess.isReady();
            itemsReady = pnnh.mcfusionagent.query.GameRuntime.available() && NativeItemQueries.isReady();
            recipesReady = pnnh.mcfusionagent.query.GameRuntime.available() && NativeRecipeQueries.isReady();
            iconsAvailable = IconService.isAvailable();
            mcpfabricPresent = ModPresence.mcpfabric();
        } catch (Throwable ignored) {
            // Unit tests / early bootstrap: report not-ready rather than failing the probe.
        }
        String iconsError = ErrorCodes.CLIENT_RENDER_UNAVAILABLE;
        try {
            if (!IconService.settings().enabled()) {
                iconsError = ErrorCodes.NOT_IMPLEMENTED;
            }
        } catch (Throwable ignored) {
            iconsError = ErrorCodes.NOT_IMPLEMENTED;
        }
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
                itemsReady,
                recipesReady,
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
