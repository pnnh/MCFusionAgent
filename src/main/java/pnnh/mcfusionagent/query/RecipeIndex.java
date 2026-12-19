package pnnh.mcfusionagent.query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Output-item index over the current {@link RecipeManager}. Rebuild after reload/sync.
 */
public final class RecipeIndex {
    private static final Logger LOGGER = LoggerFactory.getLogger(RecipeIndex.class);

    private static volatile Snapshot snapshot;

    private RecipeIndex() {}

    public static void invalidate() {
        snapshot = null;
    }

    public static Snapshot getOrBuild(RecipeManager manager, HolderLookup.Provider registries) {
        Snapshot current = snapshot;
        if (current != null && current.manager == manager) {
            return current;
        }
        Snapshot built = build(manager, registries);
        snapshot = built;
        return built;
    }

    private static Snapshot build(RecipeManager manager, HolderLookup.Provider registries) {
        Map<String, List<IndexedRecipe>> byOutput = new HashMap<>();
        Map<String, IndexedRecipe> byId = new HashMap<>();
        int skipped = 0;
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            IndexedRecipe indexed = indexOne(holder, registries);
            if (indexed == null) {
                skipped++;
                continue;
            }
            byId.put(indexed.id(), indexed);
            byOutput.computeIfAbsent(indexed.outputItemId(), key -> new ArrayList<>()).add(indexed);
        }
        Map<String, List<IndexedRecipe>> frozen = new HashMap<>();
        for (Map.Entry<String, List<IndexedRecipe>> e : byOutput.entrySet()) {
            frozen.put(e.getKey(), List.copyOf(e.getValue()));
        }
        LOGGER.debug("MCFusionAgent recipe index built: {} output recipes, {} skipped", byId.size(), skipped);
        return new Snapshot(manager, Map.copyOf(frozen), Map.copyOf(byId));
    }

    private static IndexedRecipe indexOne(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        Recipe<?> recipe = holder.value();
        ItemStack result;
        try {
            result = recipe.getResultItem(registries);
        } catch (Throwable t) {
            return null;
        }
        if (result == null || result.isEmpty()) {
            return null;
        }
        String outputId = ItemDtos.itemId(result);
        RecipeType<?> type = recipe.getType();
        ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(type);
        String categoryId = typeId == null ? "minecraft:unknown" : typeId.toString();
        return new IndexedRecipe(holder.id().toString(), outputId, categoryId, categoryId, holder);
    }

    public record IndexedRecipe(
            String id,
            String outputItemId,
            String categoryId,
            String categoryTitle,
            RecipeHolder<?> holder) {}

    public record Snapshot(
            RecipeManager manager,
            Map<String, List<IndexedRecipe>> byOutput,
            Map<String, IndexedRecipe> byId) {
        public List<IndexedRecipe> forOutput(String itemId) {
            return byOutput.getOrDefault(itemId, Collections.emptyList());
        }
    }
}
