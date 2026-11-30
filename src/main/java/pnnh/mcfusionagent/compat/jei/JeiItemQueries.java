package pnnh.mcfusionagent.compat.jei;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.google.gson.JsonObject;

import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import pnnh.mcfusionagent.query.ItemDtos;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * JEI-backed item list/get. Loaded only when JEI API is on the classpath.
 */
public final class JeiItemQueries {
    private JeiItemQueries() {}

    public static JsonObject list(JsonObject params) {
        return JeiAccess.call(runtime -> list(runtime, params));
    }

    public static JsonObject get(JsonObject params) {
        return JeiAccess.call(runtime -> get(runtime, params));
    }

    private static JsonObject list(IJeiRuntime runtime, JsonObject params) {
        String query = stringOrNull(params, "query");
        String namespace = stringOrNull(params, "namespace");
        String tag = stringOrNull(params, "tag");
        int page = params.has("page") ? params.get("page").getAsInt() : 0;
        int pageSize = params.has("pageSize") ? params.get("pageSize").getAsInt() : ItemDtos.DEFAULT_PAGE_SIZE;

        Collection<ItemStack> all = runtime.getIngredientManager().getAllItemStacks();
        List<ItemStack> matched = new ArrayList<>();
        for (ItemStack stack : all) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (ItemDtos.matches(stack, query, namespace, tag)) {
                matched.add(stack.copy());
            }
        }
        return ItemDtos.page(matched, page, pageSize);
    }

    private static JsonObject get(IJeiRuntime runtime, JsonObject params) {
        String itemId = requireItemId(params);
        ItemStack stack = findInJei(runtime, itemId);
        if (stack.isEmpty()) {
            Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(itemId))
                    .orElseThrow(() -> new RpcException(ErrorCodes.ITEM_NOT_FOUND, "unknown item id: " + itemId));
            stack = item.getDefaultInstance();
            boolean known = runtime.getIngredientManager().getAllItemStacks().stream()
                    .anyMatch(s -> ItemDtos.itemId(s).equals(itemId));
            if (!known) {
                throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "item not in JEI index: " + itemId);
            }
        }
        return ItemDtos.detail(stack);
    }

    public static ItemStack findInJei(IJeiRuntime runtime, String itemId) {
        for (ItemStack stack : runtime.getIngredientManager().getAllItemStacks()) {
            if (stack != null && !stack.isEmpty() && ItemDtos.itemId(stack).equals(itemId)) {
                return stack.copy();
            }
        }
        return ItemStack.EMPTY;
    }

    public static String requireItemId(JsonObject params) {
        if (!params.has("item") || !params.get("item").isJsonPrimitive()) {
            throw new RpcException(ErrorCodes.INVALID_REQUEST, "params.item is required");
        }
        String itemId = params.get("item").getAsString().trim();
        if (itemId.isEmpty()) {
            throw new RpcException(ErrorCodes.INVALID_REQUEST, "params.item must not be empty");
        }
        try {
            ResourceLocation.parse(itemId);
        } catch (Exception e) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "invalid item id: " + itemId);
        }
        return itemId;
    }

    private static String stringOrNull(JsonObject params, String key) {
        if (!params.has(key) || params.get(key).isJsonNull()) {
            return null;
        }
        return params.get(key).getAsString();
    }
}
