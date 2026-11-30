package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonElement;

import pnnh.mcfusionagent.compat.jei.JeiFacade;

/**
 * RPC/MCP entry for JEI items. No JEI API types — safe when JEI is absent.
 */
public final class ItemHandlers {
    public static final String METHOD_LIST = "fusion.items.list";
    public static final String METHOD_GET = "fusion.items.get";
    public static final String MCP_LIST = "fusion_list_items";
    public static final String MCP_GET = "fusion_get_item";

    private ItemHandlers() {}

    public static JsonElement handleList(RpcRequest request) {
        return JeiFacade.listItems(request);
    }

    public static JsonElement handleGet(RpcRequest request) {
        return JeiFacade.getItem(request);
    }
}
