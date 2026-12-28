package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.List;

public class RecipeGameTests {

    @GameTest
    public static void oneRecipePerCircuit(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            List<RecipeHolder<CraftingRecipe>> recipes = level.recipeAccess().recipeMap().byType(RecipeType.CRAFTING).stream()
                .filter(recipe -> recipe.value() instanceof ShapedRecipe shaped && result(shaped).is(circuit.asItem())).toList();
            helper.assertValueEqual(recipes.size(), 1, "number of recipes for " + circuit.getId());

            RecipeHolder<CraftingRecipe> recipe = recipes.getFirst();
            Identifier expected = circuit.getId();
            helper.assertValueEqual(recipe.id().identifier(), expected, "recipe id for " + circuit.getId());
            helper.assertTrue(level.getServer().getAdvancements().get(expected.withPrefix("recipes/redstone/")) != null,
                "no unlock advancement for " + expected);

            ShapedRecipe shaped = (ShapedRecipe) recipe.value();
            NonNullList<ItemStack> grid = NonNullList.create();
            shaped.getIngredients().forEach(ingredient ->
                grid.add(ingredient.map(item -> new ItemStack(item.items().findFirst().orElseThrow())).orElse(ItemStack.EMPTY)));
            CraftingInput input = CraftingInput.of(shaped.getWidth(), shaped.getHeight(), grid);
            helper.assertValueEqual(level.recipeAccess().recipeMap().getRecipesFor(RecipeType.CRAFTING, input, level)
                .map(found -> found.id().identifier()).toList(), List.of(expected), "recipes matching the ingredients of " + expected);
        }
        helper.succeed();
    }

    private static ItemStack result(ShapedRecipe recipe) {
        return recipe.assemble(CraftingInput.EMPTY);
    }
}
