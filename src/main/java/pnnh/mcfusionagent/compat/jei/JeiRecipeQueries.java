package pnnh.mcfusionagent.compat.jei;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import pnnh.mcfusionagent.query.ItemDtos;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * JEI-backed output-recipe queries. Loaded only when JEI API is on the classpath.
 */
public final class JeiRecipeQueries {
    private JeiRecipeQueries() {}

    public static JsonObject listForResult(JsonObject params) {
        return JeiAccess.call(runtime -> listForResult(runtime, params));
    }

    public static JsonObject get(JsonObject params) {
        return JeiAccess.call(runtime -> getRecipe(runtime, params));
    }

    private static JsonObject listForResult(IJeiRuntime runtime, JsonObject params) {
        String itemId = JeiItemQueries.requireItemId(params);
        ItemStack stack = JeiItemQueries.findInJei(runtime, itemId);
        if (stack.isEmpty()) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "item not in JEI index: " + itemId);
        }
        List<RecipeRef> refs = collectOutputRecipes(runtime, stack);
        JsonArray recipes = new JsonArray();
        for (RecipeRef ref : refs) {
            JsonObject o = new JsonObject();
            o.addProperty("id", ref.id());
            o.addProperty("categoryId", ref.categoryId());
            o.addProperty("categoryTitle", ref.categoryTitle());
            recipes.add(o);
        }
        JsonObject out = new JsonObject();
        out.addProperty("item", itemId);
        out.add("recipes", recipes);
        out.addProperty("total", recipes.size());
        return out;
    }

    private static JsonObject getRecipe(IJeiRuntime runtime, JsonObject params) {
        String itemId = JeiItemQueries.requireItemId(params);
        if (!params.has("recipeId") || !params.get("recipeId").isJsonPrimitive()) {
            throw new RpcException(ErrorCodes.INVALID_REQUEST, "params.recipeId is required");
        }
        String recipeId = params.get("recipeId").getAsString();
        ItemStack stack = JeiItemQueries.findInJei(runtime, itemId);
        if (stack.isEmpty()) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "item not in JEI index: " + itemId);
        }
        for (RecipeRef ref : collectOutputRecipes(runtime, stack)) {
            if (ref.id().equals(recipeId)) {
                return detail(runtime, ref, itemId);
            }
        }
        throw new RpcException(ErrorCodes.RECIPE_NOT_FOUND, "recipe not found: " + recipeId);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static List<RecipeRef> collectOutputRecipes(IJeiRuntime runtime, ItemStack stack) {
        IRecipeManager recipes = runtime.getRecipeManager();
        IFocusFactory focuses = runtime.getJeiHelpers().getFocusFactory();
        IFocus<ItemStack> focus = focuses.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
        IFocusGroup group = focuses.createFocusGroup(List.of(focus));

        List<IRecipeCategory<?>> categories = recipes.createRecipeCategoryLookup()
                .limitFocus(List.of(focus))
                .get()
                .toList();

        List<RecipeRef> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int synthetic = 0;
        for (IRecipeCategory<?> category : categories) {
            RecipeType type = category.getRecipeType();
            String categoryId = type.getUid().toString();
            String title = category.getTitle().getString();
            List<?> found = recipes.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
            for (Object recipe : found) {
                String id = recipeId(recipe, categoryId, synthetic++);
                if (!seen.add(id)) {
                    continue;
                }
                out.add(new RecipeRef(id, categoryId, title, category, recipe, group));
            }
        }
        return out;
    }

    private static String recipeId(Object recipe, String categoryId, int index) {
        if (recipe instanceof RecipeHolder<?> holder) {
            return holder.id().toString();
        }
        return categoryId + "#" + index + "#" + Integer.toHexString(System.identityHashCode(recipe));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static JsonObject detail(IJeiRuntime runtime, RecipeRef ref, String itemId) {
        JsonObject o = new JsonObject();
        o.addProperty("id", ref.id());
        o.addProperty("item", itemId);
        o.addProperty("categoryId", ref.categoryId());
        o.addProperty("categoryTitle", ref.categoryTitle());

        JsonArray inputs = new JsonArray();
        JsonArray outputs = new JsonArray();
        try {
            Optional<IRecipeLayoutDrawable> layout = runtime.getRecipeManager()
                    .createRecipeLayoutDrawable((IRecipeCategory) ref.category(), ref.recipe(), ref.focusGroup());
            layout.ifPresent(drawable -> {
                IRecipeSlotsView slots = drawable.getRecipeSlotsView();
                for (IRecipeSlotView slot : slots.getSlotViews()) {
                    RecipeIngredientRole role = slot.getRole();
                    List<String> ids = ingredientIds(slot);
                    if (role == RecipeIngredientRole.INPUT || role == RecipeIngredientRole.CATALYST) {
                        ids.forEach(inputs::add);
                    } else if (role == RecipeIngredientRole.OUTPUT) {
                        ids.forEach(outputs::add);
                    }
                }
            });
        } catch (Exception ignored) {
            // keep empty inputs/outputs rather than failing the whole recipe
        }
        if (outputs.isEmpty()) {
            outputs.add(itemId);
        }
        o.add("inputs", inputs);
        o.add("outputs", outputs);
        return o;
    }

    private static List<String> ingredientIds(IRecipeSlotView slot) {
        List<String> ids = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ITypedIngredient<?> typed : slot.getAllIngredients().toList()) {
            Object ing = typed.getIngredient();
            if (ing instanceof ItemStack stack && !stack.isEmpty()) {
                String id = ItemDtos.itemId(stack);
                if (seen.add(id)) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    private record RecipeRef(
            String id,
            String categoryId,
            String categoryTitle,
            IRecipeCategory<?> category,
            Object recipe,
            IFocusGroup focusGroup) {}
}
