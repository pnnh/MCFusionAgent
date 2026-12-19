package pnnh.mcfusionagent.rpc;

/** Structured error codes for HTTP RPC / MCP. */
public final class ErrorCodes {
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String METHOD_NOT_FOUND = "METHOD_NOT_FOUND";
    public static final String NOT_IMPLEMENTED = "NOT_IMPLEMENTED";
    public static final String JEI_UNAVAILABLE = "JEI_UNAVAILABLE";
    public static final String JEI_NOT_READY = "JEI_NOT_READY";
    public static final String RECIPE_NOT_FOUND = "RECIPE_NOT_FOUND";
    public static final String RECIPES_NOT_READY = "RECIPES_NOT_READY";
    public static final String GAME_NOT_READY = "GAME_NOT_READY";
    public static final String CLIENT_RENDER_UNAVAILABLE = "CLIENT_RENDER_UNAVAILABLE";
    public static final String CA_UNAVAILABLE = "CA_UNAVAILABLE";
    public static final String CA_NOT_READY = "CA_NOT_READY";
    public static final String ITEM_NOT_FOUND = "ITEM_NOT_FOUND";
    public static final String UNCALCULABLE = "UNCALCULABLE";
    public static final String UNOBTAINABLE = "UNOBTAINABLE";
    public static final String INTERNAL = "INTERNAL";
    public static final String INVALID_REQUEST = "INVALID_REQUEST";

    private ErrorCodes() {}
}
