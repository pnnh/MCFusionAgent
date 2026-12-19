package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import pnnh.mcfusionagent.compat.ModPresence;
import pnnh.mcfusionagent.compat.jei.JeiFacade;

/**
 * Optional JEI enhancement endpoints. Default item/recipe queries stay native.
 */
public final class JeiEnhanceHandlers {
    public static final String METHOD_STATUS = "fusion.jei.status";
    public static final String METHOD_LIST = "fusion.jei.recipes.listForResult";
    public static final String MCP_STATUS = "fusion_jei_status";
    public static final String MCP_LIST = "fusion_jei_list_recipes_for";

    private JeiEnhanceHandlers() {}

    public static JsonObject status() {
        boolean present = ModPresence.jei();
        boolean ready = present && JeiFacade.isRuntimeReady();
        JsonObject o = new JsonObject();
        o.addProperty("present", present);
        o.addProperty("ready", ready);
        if (!present) {
            o.addProperty("error", ErrorCodes.JEI_UNAVAILABLE);
        } else if (!ready) {
            o.addProperty("error", ErrorCodes.JEI_NOT_READY);
        }
        return o;
    }

    public static JsonElement handleStatus(RpcRequest request) {
        return status();
    }

    public static JsonElement handleList(RpcRequest request) {
        return JeiFacade.listRecipesForResult(request);
    }
}
