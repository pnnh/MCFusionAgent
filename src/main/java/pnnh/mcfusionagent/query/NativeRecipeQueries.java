package pnnh.mcfusionagent.query;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import pnnh.mcfusionagent.query.RecipeIndex.IndexedRecipe;
import pnnh.mcfusionagent.query.RecipeIndex.Snapshot;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * RecipeManager-backed output recipe queries for client and dedicated server.
 */
public final class NativeRecipeQueries {
    private NativeRecipeQueries() {}

    public static boolean isReady() {
        return GameThreads.isAvailable()
                && GameThreads.recipeManagerOrNull() != null
                && GameThreads.registriesOrNull() != null;
    }

    public static JsonObject listForResult(JsonObject params) {
        return GameThreads.call(() -> listOnGameThread(params));
    }

    public static JsonObject get(JsonObject params) {
        return GameThreads.call(() -> getOnGameThread(params));
    }

    private static JsonObject listOnGameThread(JsonObject params) {
        RecipeManager manager = requireRecipes();
        HolderLookup.Provider registries = requireRegistries();
        String itemId = NativeItemQueries.requireItemId(params);
        Item item = NativeItemQueries.requireItem(itemId);
        if (item == Items.AIR) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "unknown item id: " + itemId);
        }
        Snapshot snap = RecipeIndex.getOrBuild(manager, registries);
        JsonArray recipes = new JsonArray();
        for (IndexedRecipe indexed : snap.forOutput(itemId)) {
            JsonObject o = new JsonObject();
            o.addProperty("id", indexed.id());
            o.addProperty("categoryId", indexed.categoryId());
            o.addProperty("categoryTitle", indexed.categoryTitle());
            recipes.add(o);
        }
        JsonObject out = new JsonObject();
        out.addProperty("item", itemId);
        out.add("recipes", recipes);
        out.addProperty("total", recipes.size());
        return out;
    }

    private static JsonObject getOnGameThread(JsonObject params) {
        RecipeManager manager = requireRecipes();
        HolderLookup.Provider registries = requireRegistries();
        String itemId = NativeItemQueries.requireItemId(params);
        NativeItemQueries.requireItem(itemId);
        if (!params.has("recipeId") || !params.get("recipeId").isJsonPrimitive()) {
            throw new RpcException(ErrorCodes.INVALID_REQUEST, "params.recipeId is required");
        }
        String recipeId = params.get("recipeId").getAsString();
        Snapshot snap = RecipeIndex.getOrBuild(manager, registries);
        IndexedRecipe indexed = snap.byId().get(recipeId);
        if (indexed == null || !itemId.equals(indexed.outputItemId())) {
            throw new RpcException(ErrorCodes.RECIPE_NOT_FOUND, "recipe not found: " + recipeId);
        }
        return detail(indexed, itemId, registries);
    }

    private static JsonObject detail(IndexedRecipe indexed, String itemId, HolderLookup.Provider registries) {
        RecipeHolder<?> holder = indexed.holder();
        Recipe<?> recipe = holder.value();
        JsonObject o = new JsonObject();
        o.addProperty("id", indexed.id());
        o.addProperty("item", itemId);
        o.addProperty("categoryId", indexed.categoryId());
        o.addProperty("categoryTitle", indexed.categoryTitle());
        o.add("inputs", ingredientIds(recipe));
        JsonArray outputs = new JsonArray();
        try {
            ItemStack result = recipe.getResultItem(registries);
            if (result != null && !result.isEmpty()) {
                outputs.add(ItemDtos.itemId(result));
            }
        } catch (Throwable ignored) {
            // keep fallback below
        }
        if (outputs.isEmpty()) {
            outputs.add(itemId);
        }
        o.add("outputs", outputs);
        return o;
    }

    private static JsonArray ingredientIds(Recipe<?> recipe) {
        Set<String> seen = new LinkedHashSet<>();
        try {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient == null || ingredient.isEmpty()) {
                    continue;
                }
                ItemStack[] stacks = ingredient.getItems();
                if (stacks == null) {
                    continue;
                }
                for (ItemStack stack : stacks) {
                    if (stack == null || stack.isEmpty()) {
                        continue;
                    }
                    seen.add(ItemDtos.itemId(stack));
                }
            }
        } catch (Throwable ignored) {
            // incomplete custom recipes keep whatever was collected
        }
        JsonArray inputs = new JsonArray();
        seen.forEach(inputs::add);
        return inputs;
    }

    private static RecipeManager requireRecipes() {
        RecipeManager manager = GameThreads.recipeManagerOrNull();
        if (manager == null) {
            throw new RpcException(ErrorCodes.RECIPES_NOT_READY, "recipes not loaded yet");
        }
        return manager;
    }

    private static HolderLookup.Provider requireRegistries() {
        HolderLookup.Provider registries = GameThreads.registriesOrNull();
        if (registries == null) {
            throw new RpcException(ErrorCodes.RECIPES_NOT_READY, "recipe registries not ready");
        }
        return registries;
    }
}
