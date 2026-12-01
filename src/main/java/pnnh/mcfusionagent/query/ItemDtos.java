package pnnh.mcfusionagent.query;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import pnnh.mcfusionagent.bridge.BridgeLifecycle;
import pnnh.mcfusionagent.icon.IconService;

/**
 * Item JSON helpers and list filtering/paging (pure where possible).
 */
public final class ItemDtos {
    public static final int DEFAULT_PAGE_SIZE = ItemPaging.DEFAULT_PAGE_SIZE;
    public static final int MAX_PAGE_SIZE = ItemPaging.MAX_PAGE_SIZE;

    private static volatile Supplier<String> iconBaseUrlSupplier = () -> {
        var cfg = BridgeLifecycle.config();
        return cfg == null ? null : cfg.baseUrl();
    };

    private ItemDtos() {}

    /** Unit tests: override bridge base URL used for iconUrl. */
    public static void setIconBaseUrlSupplierForTest(Supplier<String> supplier) {
        iconBaseUrlSupplier = supplier == null ? () -> null : supplier;
    }

    public static String itemId(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "minecraft:air" : key.toString();
    }

    public static JsonObject summary(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String id = key == null ? "minecraft:air" : key.toString();
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("displayName", stack.getHoverName().getString());
        o.addProperty("modId", key == null ? "minecraft" : key.getNamespace());
        IconService.iconUrl(iconBaseUrlSupplier.get(), id).ifPresent(url -> o.addProperty("iconUrl", url));
        return o;
    }

    public static JsonObject detail(ItemStack stack) {
        JsonObject o = summary(stack);
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String modId = key == null ? "minecraft" : key.getNamespace();
        o.addProperty("modName", ModList.get().getModContainerById(modId)
                .map(c -> c.getModInfo().getDisplayName())
                .orElse(modId));
        JsonArray tags = new JsonArray();
        stack.getTags().map(TagKey::location).map(ResourceLocation::toString).sorted().forEach(tags::add);
        o.add("tags", tags);
        o.add("creativeTabs", new JsonArray()); // filled when cheaply available
        return o;
    }

    public static int clampPageSize(int pageSize) {
        return ItemPaging.clampPageSize(pageSize);
    }

    public static boolean matches(
            ItemStack stack,
            String query,
            String namespace,
            String tag) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null) {
            return false;
        }
        if (namespace != null && !namespace.isBlank() && !namespace.equals(key.getNamespace())) {
            return false;
        }
        if (query != null && !query.isBlank()) {
            String q = query.toLowerCase(Locale.ROOT);
            String id = key.toString().toLowerCase(Locale.ROOT);
            String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            if (!id.contains(q) && !name.contains(q) && !key.getPath().toLowerCase(Locale.ROOT).contains(q)) {
                return false;
            }
        }
        if (tag != null && !tag.isBlank()) {
            ResourceLocation tagId;
            try {
                tagId = ResourceLocation.parse(tag);
            } catch (Exception e) {
                return false;
            }
            TagKey<Item> tagKey = TagKey.create(BuiltInRegistries.ITEM.key(), tagId);
            if (!stack.is(tagKey)) {
                return false;
            }
        }
        return true;
    }

    public static JsonObject page(List<ItemStack> matched, int page, int pageSize) {
        int size = clampPageSize(pageSize);
        int p = Math.max(0, page);
        int total = matched.size();
        int totalPages = total == 0 ? 0 : (total + size - 1) / size;
        int from = Math.min(p * size, total);
        int to = Math.min(from + size, total);
        JsonArray items = new JsonArray();
        for (int i = from; i < to; i++) {
            items.add(summary(matched.get(i)));
        }
        JsonObject out = new JsonObject();
        out.add("items", items);
        out.addProperty("page", p);
        out.addProperty("pageSize", size);
        out.addProperty("total", total);
        out.addProperty("totalPages", totalPages);
        return out;
    }

}
