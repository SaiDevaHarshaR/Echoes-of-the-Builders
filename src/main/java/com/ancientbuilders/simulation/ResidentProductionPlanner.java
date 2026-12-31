package com.ancientbuilders.simulation;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pure recipe definitions for real, input-consuming Builder work orders. */
public final class ResidentProductionPlanner {
    private static final List<Recipe> RECIPES = List.of(
            recipe("craftsperson", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:wheat", 3)), "minecraft:bread", 1),
            recipe("stoneworker", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:stone", 4)), "minecraft:stone_bricks", 4),
            recipe("scribe", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:sugar_cane", 3)), "minecraft:paper", 3),
            recipe("cartographer", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:paper", 8), ingredient("minecraft:compass", 1)), "minecraft:map", 1),
            recipe("astronomer", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:amethyst_shard", 1), ingredient("minecraft:copper_ingot", 2)),
                    "minecraft:spyglass", 1),
            recipe("sentinel", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:iron_ingot", 6)), "minecraft:iron_bars", 16),
            recipe("weaver", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:white_wool", 2)), "minecraft:white_carpet", 3),
            recipe("relic_keeper", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:echo_shard", 8), ingredient("minecraft:compass", 1)),
                    "minecraft:recovery_compass", 1),
            recipe("archivist", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:book", 1), ingredient("minecraft:feather", 1),
                            ingredient("minecraft:ink_sac", 1)), "minecraft:writable_book", 1),
            recipe("caretaker", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:wheat", 9)), "minecraft:hay_block", 1),
            recipe("scout", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:flint", 1), ingredient("minecraft:stick", 1),
                            ingredient("minecraft:feather", 1)), "minecraft:arrow", 4),
            recipe("scholar", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:iron_ingot", 4), ingredient("minecraft:redstone", 1)),
                    "minecraft:compass", 1),
            recipe("envoy", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:white_wool", 6), ingredient("minecraft:stick", 1)),
                    "minecraft:white_banner", 1),
            recipe("trader", "minecraft:crafting_table",
                    List.of(ingredient("minecraft:apple", 1), ingredient("minecraft:gold_ingot", 8)),
                    "minecraft:golden_apple", 1)
    );

    private ResidentProductionPlanner() {}

    public static Optional<Recipe> recipeFor(String occupation) {
        if (occupation == null) return Optional.empty();
        return RECIPES.stream().filter(recipe -> recipe.occupation().equalsIgnoreCase(occupation)).findFirst();
    }

    public static List<Recipe> recipes() { return RECIPES; }

    /** A first batch is immediately eligible; later batches require a monotonic cooldown. */
    public static boolean mayRunBatch(long nowTick, long lastTick, boolean hasProduced,
                                      int batchesToday, long cooldownTicks, int dailyLimit) {
        if (batchesToday < 0 || dailyLimit < 1 || batchesToday >= dailyLimit
                || cooldownTicks < 0 || nowTick < 0 || lastTick < 0) return false;
        if (!hasProduced) return true;
        return nowTick >= lastTick && nowTick - lastTick >= cooldownTicks;
    }

    /** Ensures a one-container batch has all ingredients and enough space for its output. */
    public static boolean canProduce(Recipe recipe, Map<String, Integer> available,
                                     int outputCapacity) {
        if (recipe == null || available == null || outputCapacity < recipe.outputCount()) return false;
        for (Ingredient ingredient : recipe.ingredients()) {
            if (Math.max(0, available.getOrDefault(ingredient.itemId(), 0)) < ingredient.count()) return false;
        }
        return true;
    }

    private static Recipe recipe(String occupation, String station, List<Ingredient> ingredients,
                                 String output, int outputCount) {
        return new Recipe(occupation, station, ingredients, output, outputCount);
    }

    private static Ingredient ingredient(String item, int count) { return new Ingredient(item, count); }

    public record Ingredient(String itemId, int count) {
        public Ingredient {
            if (itemId == null || itemId.isBlank() || count < 1 || count > 64) {
                throw new IllegalArgumentException("Invalid resident production ingredient");
            }
        }
    }

    public record Recipe(String occupation, String stationId, List<Ingredient> ingredients,
                         String outputItemId, int outputCount) {
        public Recipe {
            if (occupation == null || occupation.isBlank() || stationId == null || stationId.isBlank()
                    || ingredients == null || ingredients.isEmpty() || outputItemId == null
                    || outputItemId.isBlank() || outputCount < 1 || outputCount > 64) {
                throw new IllegalArgumentException("Invalid resident production recipe");
            }
            ingredients = List.copyOf(ingredients);
        }
    }
}
