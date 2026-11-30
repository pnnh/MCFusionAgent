package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonElement;

import pnnh.mcfusionagent.compat.jei.JeiFacade;

/**
 * RPC/MCP entry for JEI output recipes. No JEI API types — safe when JEI is absent.
 */
public final class RecipeHandlers {
    public static final String METHOD_LIST = "fusion.recipes.listForResult";
    public static final String METHOD_GET = "fusion.recipes.get";
    public static final String MCP_LIST = "fusion_list_recipes_for";
    public static final String MCP_GET = "fusion_get_recipe";

    private RecipeHandlers() {}

    public static JsonElement handleList(RpcRequest request) {
        return JeiFacade.listRecipesForResult(request);
    }

    public static JsonElement handleGet(RpcRequest request) {
        return JeiFacade.getRecipe(request);
    }
}
