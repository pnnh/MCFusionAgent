package pnnh.mcfusionagent.query;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * Registry-backed item list/get for both client and dedicated server.
 */
public final class NativeItemQueries {
    private NativeItemQueries() {}

    public static boolean isReady() {
        return GameThreads.isAvailable();
    }

    public static JsonObject list(JsonObject params) {
        return GameThreads.call(() -> listOnGameThread(params));
    }

    public static JsonObject get(JsonObject params) {
        return GameThreads.call(() -> getOnGameThread(params));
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

    public static Item requireItem(String itemId) {
        ResourceLocation id;
        try {
            id = ResourceLocation.parse(itemId);
        } catch (Exception e) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "invalid item id: " + itemId);
        }
        return BuiltInRegistries.ITEM.getOptional(id)
                .orElseThrow(() -> new RpcException(ErrorCodes.ITEM_NOT_FOUND, "unknown item id: " + itemId));
    }

    public static boolean tagsBound() {
        return BuiltInRegistries.ITEM.getTagNames().findAny().isPresent();
    }

    private static JsonObject listOnGameThread(JsonObject params) {
        requireGame();
        String query = stringOrNull(params, "query");
        String namespace = stringOrNull(params, "namespace");
        String tag = stringOrNull(params, "tag");
        if (tag != null && !tag.isBlank()) {
            requireTags();
        }
        int page = params.has("page") ? params.get("page").getAsInt() : 0;
        int pageSize = params.has("pageSize") ? params.get("pageSize").getAsInt() : ItemDtos.DEFAULT_PAGE_SIZE;

        List<ItemStack> matched = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == null || item == Items.AIR) {
                continue;
            }
            ItemStack stack = item.getDefaultInstance();
            if (stack.isEmpty()) {
                continue;
            }
            if (ItemDtos.matches(stack, query, namespace, tag)) {
                matched.add(stack);
            }
        }
        return ItemDtos.page(matched, page, pageSize);
    }

    private static JsonObject getOnGameThread(JsonObject params) {
        requireGame();
        requireTags();
        String itemId = requireItemId(params);
        Item item = requireItem(itemId);
        if (item == Items.AIR) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "unknown item id: " + itemId);
        }
        ItemStack stack = item.getDefaultInstance();
        if (stack.isEmpty()) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "empty default stack: " + itemId);
        }
        return ItemDtos.detail(stack);
    }

    private static void requireGame() {
        if (!GameThreads.isAvailable()) {
            throw new RpcException(ErrorCodes.GAME_NOT_READY, "game instance not available");
        }
    }

    private static void requireTags() {
        if (!tagsBound()) {
            throw new RpcException(ErrorCodes.GAME_NOT_READY, "item tags not bound yet");
        }
    }

    private static String stringOrNull(JsonObject params, String key) {
        if (!params.has(key) || params.get(key).isJsonNull()) {
            return null;
        }
        return params.get(key).getAsString();
    }
}
