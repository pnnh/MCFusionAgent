package pnnh.mcfusionagent.rpc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import pnnh.mcfusionagent.compat.complexity.ComplexityAccess;
import pnnh.mcfusionagent.query.CostDto;
import pnnh.mcfusionagent.query.CostDto.ScoreParts;

/**
 * {@code fusion.cost.*} handlers shared by HTTP RPC and MCP tools.
 */
public final class CostHandlers {
    public static final String METHOD_GET = "fusion.cost.get";
    public static final String METHOD_STATUS = "fusion.cost.status";
    public static final String MCP_GET = "fusion_get_cost";
    public static final String MCP_STATUS = "fusion_cost_status";

    private CostHandlers() {}

    public static JsonObject status(String side) {
        boolean present = ComplexityAccess.isModPresent();
        boolean available = present && ComplexityAccess.isApiAvailable();
        boolean ready = available && ComplexityAccess.isReady();
        JsonObject o = new JsonObject();
        o.addProperty("present", present);
        o.addProperty("available", available);
        o.addProperty("ready", ready);
        o.addProperty("modId", "complexityanalyzer");
        o.addProperty("side", side);
        return o;
    }

    public static JsonObject get(RpcRequest request) {
        requireCaReady();
        String itemId = readItemId(request);
        Item item = resolveItem(itemId);
        ComplexityAccess.ItemCost cost = ComplexityAccess.queryItem(item)
                .orElseThrow(() -> new RpcException(ErrorCodes.CA_NOT_READY, "Complexity Analyzer analysis not ready"));
        ScoreParts parts = CostDto.classifyScore(cost.score());
        return CostDto.report(
                itemId,
                true,
                parts.valid(),
                parts.finiteScore(),
                parts.scoreSpecial(),
                cost.tier(),
                parts.error());
    }

    public static JsonElement handleGet(RpcRequest request) {
        return get(request);
    }

    public static JsonElement handleStatus(RpcRequest request, String side) {
        return status(side);
    }

    private static void requireCaReady() {
        if (!ComplexityAccess.isModPresent() || !ComplexityAccess.isApiAvailable()) {
            throw new RpcException(ErrorCodes.CA_UNAVAILABLE, "Complexity Analyzer not present");
        }
        if (!ComplexityAccess.isReady()) {
            throw new RpcException(ErrorCodes.CA_NOT_READY, "Complexity Analyzer analysis not ready");
        }
    }

    private static String readItemId(RpcRequest request) {
        JsonObject params = request.params();
        if (!params.has("item") || !params.get("item").isJsonPrimitive()) {
            throw new RpcException(ErrorCodes.INVALID_REQUEST, "params.item (registry id) is required");
        }
        String itemId = params.get("item").getAsString().trim();
        if (itemId.isEmpty()) {
            throw new RpcException(ErrorCodes.INVALID_REQUEST, "params.item must not be empty");
        }
        return itemId;
    }

    private static Item resolveItem(String itemId) {
        ResourceLocation id;
        try {
            id = ResourceLocation.parse(itemId);
        } catch (Exception e) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "invalid item id: " + itemId);
        }
        return BuiltInRegistries.ITEM.getOptional(id)
                .orElseThrow(() -> new RpcException(ErrorCodes.ITEM_NOT_FOUND, "unknown item id: " + itemId));
    }
}
