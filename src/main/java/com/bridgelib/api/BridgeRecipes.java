package com.bridgelib.api;

import com.bridgelib.core.DynamicRecipeInjector;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Objects;

public final class BridgeRecipes {

    public static final String FARMERS_DELIGHT = "farmersdelight";
    public static final String CREATE = "create";

    private static final int COOKING_POT_MAX_INPUTS = 6;

    private BridgeRecipes() {
    }

    public static void addCuttingRecipe(final ResourceLocation id, final Ingredient input, final ItemStack output, final int count) {
        requireIngredient(input, "input");
        requireStack(output, "output");
        final JsonElement tool = toolTag("forge:tools/knives");
        addCuttingInternal(id, input, tool, output, count);
    }

    public static void addCuttingRecipe(final ResourceLocation id, final Ingredient input, final Ingredient tool, final ItemStack output, final int count) {
        requireIngredient(input, "input");
        requireIngredient(tool, "tool");
        requireStack(output, "output");
        addCuttingInternal(id, input, null, output, count, tool);
    }

    public static void addCookingPotRecipe(final ResourceLocation id, final List<Ingredient> inputs, final ItemStack output, final float xp, final int cookTime) {
        addCookingPotRecipe(id, inputs, output, ItemStack.EMPTY, xp, cookTime);
    }

    public static void addCookingPotRecipe(final ResourceLocation id, final List<Ingredient> inputs, final ItemStack output, final ItemStack container, final float xp, final int cookTime) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(inputs, "inputs");
        Objects.requireNonNull(container, "container");
        requireStack(output, "output");
        if (inputs.isEmpty() || inputs.size() > COOKING_POT_MAX_INPUTS) {
            throw new IllegalArgumentException("Cooking pot recipe " + id + " requires 1 to " + COOKING_POT_MAX_INPUTS + " inputs");
        }
        final List<Ingredient> ingredients = List.copyOf(inputs);
        for (final Ingredient ingredient : ingredients) {
            requireIngredient(ingredient, "input");
        }
        final ItemStack result = output.copy();
        final ItemStack containerCopy = container.copy();
        final float experience = Math.max(0.0F, xp);
        final int time = Math.max(1, cookTime);
        DynamicRecipeInjector.register(id, () -> {
            final JsonObject json = base("farmersdelight:cooking", FARMERS_DELIGHT);
            json.add("ingredients", ingredients(ingredients));
            json.add("result", stack(result, result.getCount()));
            if (!containerCopy.isEmpty()) {
                json.add("container", stack(containerCopy, 1));
            }
            json.addProperty("experience", experience);
            json.addProperty("cookingtime", time);
            return json;
        });
    }

    public static void addMillingRecipe(final ResourceLocation id, final Ingredient input, final ItemStack output, final int duration) {
        addCreateProcessing(id, "create:milling", input, output, Math.max(1, duration), true);
    }

    public static void addCrushingRecipe(final ResourceLocation id, final Ingredient input, final ItemStack output, final int duration) {
        addCreateProcessing(id, "create:crushing", input, output, Math.max(1, duration), true);
    }

    public static void addPressingRecipe(final ResourceLocation id, final Ingredient input, final ItemStack output) {
        addCreateProcessing(id, "create:pressing", input, output, 0, false);
    }

    public static void addRawRecipe(final ResourceLocation id, final JsonObject json) {
        DynamicRecipeInjector.register(id, json);
    }

    public static boolean removeRecipe(final ResourceLocation id) {
        return DynamicRecipeInjector.unregister(id);
    }

    private static void addCuttingInternal(final ResourceLocation id, final Ingredient input, final JsonElement fixedTool, final ItemStack output, final int count, final Ingredient... customTool) {
        Objects.requireNonNull(id, "id");
        final ItemStack result = output.copy();
        final int resultCount = Math.max(1, count);
        final Ingredient toolIngredient = customTool.length > 0 ? customTool[0] : null;
        DynamicRecipeInjector.register(id, () -> {
            final JsonObject json = base("farmersdelight:cutting", FARMERS_DELIGHT);
            final JsonArray ingredients = new JsonArray();
            ingredients.add(input.toJson());
            json.add("ingredients", ingredients);
            json.add("tool", toolIngredient != null ? toolIngredient.toJson() : fixedTool);
            final JsonArray results = new JsonArray();
            results.add(stack(result, resultCount));
            json.add("result", results);
            return json;
        });
    }

    private static void addCreateProcessing(final ResourceLocation id, final String type, final Ingredient input, final ItemStack output, final int duration, final boolean timed) {
        Objects.requireNonNull(id, "id");
        requireIngredient(input, "input");
        requireStack(output, "output");
        final ItemStack result = output.copy();
        DynamicRecipeInjector.register(id, () -> {
            final JsonObject json = base(type, CREATE);
            final JsonArray ingredients = new JsonArray();
            ingredients.add(input.toJson());
            json.add("ingredients", ingredients);
            final JsonArray results = new JsonArray();
            results.add(stack(result, result.getCount()));
            json.add("results", results);
            if (timed) {
                json.addProperty("processingTime", duration);
            }
            return json;
        });
    }

    private static JsonObject base(final String type, final String requiredMod) {
        final JsonObject json = new JsonObject();
        final JsonArray conditions = new JsonArray();
        final JsonObject condition = new JsonObject();
        condition.addProperty("type", "forge:mod_loaded");
        condition.addProperty("modid", requiredMod);
        conditions.add(condition);
        json.add("conditions", conditions);
        json.addProperty("type", type);
        return json;
    }

    private static JsonObject toolTag(final String tag) {
        final JsonObject tool = new JsonObject();
        tool.addProperty("tag", tag);
        return tool;
    }

    private static JsonArray ingredients(final List<Ingredient> list) {
        final JsonArray array = new JsonArray();
        for (final Ingredient ingredient : list) {
            array.add(ingredient.toJson());
        }
        return array;
    }

    private static JsonObject stack(final ItemStack stack, final int count) {
        final ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) {
            throw new IllegalStateException("Item is not registered: " + stack.getItem());
        }
        final JsonObject json = new JsonObject();
        json.addProperty("item", key.toString());
        if (count > 1) {
            json.addProperty("count", count);
        }
        if (stack.hasTag()) {
            json.addProperty("nbt", stack.getTag().toString());
        }
        return json;
    }

    private static void requireIngredient(final Ingredient ingredient, final String name) {
        Objects.requireNonNull(ingredient, name);
        if (ingredient == Ingredient.EMPTY) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
    }

    private static void requireStack(final ItemStack stack, final String name) {
        Objects.requireNonNull(stack, name);
        if (stack.isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
    }
}
