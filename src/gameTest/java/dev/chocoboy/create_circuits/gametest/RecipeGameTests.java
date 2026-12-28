package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipeGameTests {

    private static final Set<String> COMMON = Set.of("not_gate", "nand_gate", "nor_gate", "xnor_gate");

    @GameTest(template = "platform")
    public static void oneRecipePerCircuit(GameTestHelper helper) {
        var level = helper.getLevel();
        boolean withCreate = ModList.get().isLoaded("create");
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            List<RecipeHolder<CraftingRecipe>> recipes = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(recipe -> recipe.value().getResultItem(level.registryAccess()).is(circuit.asItem())).toList();
            helper.assertValueEqual(recipes.size(), 1, "number of recipes for " + circuit.getId());

            RecipeHolder<CraftingRecipe> recipe = recipes.getFirst();
            ResourceLocation expected = withCreate || COMMON.contains(circuit.getId().getPath())
                ? circuit.getId() : circuit.getId().withSuffix("_from_quartz");
            helper.assertValueEqual(recipe.id(), expected, "recipe id for " + circuit.getId());
            helper.assertTrue(level.getServer().getAdvancements().get(expected.withPrefix("recipes/redstone/")) != null,
                "no unlock advancement for " + expected);

            ShapedRecipe shaped = (ShapedRecipe) recipe.value();
            NonNullList<ItemStack> grid = NonNullList.create();
            shaped.getIngredients().forEach(ingredient ->
                grid.add(ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getItems()[0].copy()));
            CraftingInput input = CraftingInput.of(shaped.getWidth(), shaped.getHeight(), grid);
            helper.assertValueEqual(level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, level).stream()
                .map(RecipeHolder::id).toList(), List.of(expected), "recipes matching the ingredients of " + expected);
        }
        helper.succeed();
    }
}
