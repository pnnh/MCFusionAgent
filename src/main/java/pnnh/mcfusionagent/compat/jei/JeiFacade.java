package pnnh.mcfusionagent.compat.jei;

import java.lang.reflect.InvocationTargetException;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import pnnh.mcfusionagent.compat.ModPresence;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;
import pnnh.mcfusionagent.rpc.RpcRequest;

/**
 * JEI entry points with no hard JEI API types in this class file.
 * Safe to load when the JEI mod is absent.
 */
public final class JeiFacade {
    private static final String ACCESS = "pnnh.mcfusionagent.compat.jei.JeiAccess";
    private static final String ITEMS = "pnnh.mcfusionagent.compat.jei.JeiItemQueries";
    private static final String RECIPES = "pnnh.mcfusionagent.compat.jei.JeiRecipeQueries";

    private JeiFacade() {}

    public static boolean isRuntimeReady() {
        if (!ModPresence.jei()) {
            return false;
        }
        try {
            Class<?> access = Class.forName(ACCESS);
            return (Boolean) access.getMethod("isRuntimeReady").invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }

    public static JsonElement listItems(RpcRequest request) {
        return invoke(ITEMS, "list", request.params());
    }

    public static JsonElement getItem(RpcRequest request) {
        return invoke(ITEMS, "get", request.params());
    }

    public static JsonElement listRecipesForResult(RpcRequest request) {
        return invoke(RECIPES, "listForResult", request.params());
    }

    public static JsonElement getRecipe(RpcRequest request) {
        return invoke(RECIPES, "get", request.params());
    }

    private static JsonElement invoke(String className, String method, JsonObject params) {
        if (!ModPresence.jei()) {
            throw new RpcException(ErrorCodes.JEI_UNAVAILABLE, "JEI mod not present");
        }
        try {
            Class<?> type = Class.forName(className);
            Object result = type.getMethod(method, JsonObject.class).invoke(null, params);
            return (JsonElement) result;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            if (cause instanceof RpcException rpc) {
                throw rpc;
            }
            if (cause instanceof NoClassDefFoundError || cause instanceof ClassNotFoundException) {
                throw new RpcException(ErrorCodes.JEI_UNAVAILABLE, "JEI API not available");
            }
            throw new RpcException(ErrorCodes.INTERNAL,
                    cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage());
        } catch (NoClassDefFoundError | ClassNotFoundException e) {
            throw new RpcException(ErrorCodes.JEI_UNAVAILABLE, "JEI API not available");
        } catch (ReflectiveOperationException e) {
            throw new RpcException(ErrorCodes.INTERNAL,
                    e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }
}
