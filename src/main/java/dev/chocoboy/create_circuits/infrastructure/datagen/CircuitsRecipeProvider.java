package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipCopyRecipe;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class CircuitsRecipeProvider extends RecipeProvider {

    public CircuitsRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        ModLoadedCondition withCreate = new ModLoadedCondition(CreateCircuits.CREATE_ID);
        Item electronTube = createItem("electron_tube");

        buildCommonRecipes(output);
        buildCreateRecipes(output.withConditions(withCreate), electronTube);
        buildCoreRecipes(output.withConditions(withCreate), electronTube, "has_electron_tube", DeferredHolder::getId);
        buildCoreRecipes(output.withConditions(new NotCondition(withCreate)), Items.QUARTZ, "has_quartz",
            block -> block.getId().withSuffix("_from_quartz"));
        SpecialRecipeBuilder.special(ChipCopyRecipe::new).save(output, CircuitsRecipes.CHIP_COPY.getId());
    }

    private void buildCreateRecipes(RecipeOutput output, Item electronTube) {
        // Kinetic Threshold
        Item cogwheel = createItem("cogwheel");
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CreateCircuitsBlocks.KINETIC_THRESHOLD.get())
                .pattern("RWR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('W', cogwheel)
                .define('I', Items.IRON_INGOT)
                .define('E', electronTube)
                .unlockedBy("has_electron_tube", has(electronTube))
                .save(output);

        // Logic Clutch
        Item clutch = createItem("clutch");
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CreateCircuitsBlocks.LOGIC_CLUTCH.get())
                .pattern("RCR")
                .pattern(" E ")
                .define('R', Items.REDSTONE)
                .define('C', clutch)
                .define('E', electronTube)
                .unlockedBy("has_clutch", has(clutch))
                .save(output);
    }

    private static Item createItem(String name) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(CreateCircuits.CREATE_ID, name))
            .orElseThrow();
    }

    private void buildCommonRecipes(RecipeOutput output) {
        // NOT Gate
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NOT_GATE.get())
                .pattern("TIT")
                .define('T', Items.REDSTONE_TORCH)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_redstone_torch", has(Items.REDSTONE_TORCH))
                .save(output);

        // NAND Gate
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NAND_GATE.get())
                .pattern(" T ")
                .pattern("AIA")
                .define('T', Items.REDSTONE_TORCH)
                .define('A', CircuitsBlocks.AND_GATE.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_and_gate", has(CircuitsBlocks.AND_GATE.get()))
                .save(output);

        // NOR Gate
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NOR_GATE.get())
                .pattern(" T ")
                .pattern("OIO")
                .define('T', Items.REDSTONE_TORCH)
                .define('O', CircuitsBlocks.OR_GATE.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_or_gate", has(CircuitsBlocks.OR_GATE.get()))
                .save(output);

        // XNOR Gate
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.XNOR_GATE.get())
                .pattern(" T ")
                .pattern("XIX")
                .define('T', Items.REDSTONE_TORCH)
                .define('X', CircuitsBlocks.XOR_GATE.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_xor_gate", has(CircuitsBlocks.XOR_GATE.get()))
                .save(output);
    }

    private void buildCoreRecipes(RecipeOutput output, Item core, String coreCriterion,
                                  Function<DeferredHolder<?, ?>, ResourceLocation> id) {
        // AND Gate
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.AND_GATE.get())
                .pattern("RIR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy(coreCriterion, has(core))
                .save(output, id.apply(CircuitsBlocks.AND_GATE));

        // OR Gate
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.OR_GATE.get())
                .pattern("RER")
                .pattern("III")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy(coreCriterion, has(core))
                .save(output, id.apply(CircuitsBlocks.OR_GATE));

        // XOR Gate
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.XOR_GATE.get())
                .pattern("CEC")
                .pattern("I I")
                .define('C', Items.COMPARATOR)
                .define('E', core)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output, id.apply(CircuitsBlocks.XOR_GATE));

        // Adder
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.ADDER.get())
                .pattern("RCR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output, id.apply(CircuitsBlocks.ADDER));

        // Subtractor
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SUBTRACTOR.get())
                .pattern("R R")
                .pattern("IEI")
                .pattern(" C ")
                .define('R', Items.REDSTONE)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output, id.apply(CircuitsBlocks.SUBTRACTOR));

        // Multiplier
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MULTIPLIER.get())
                .pattern("RGR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('G', Items.GOLD_INGOT)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_gold", has(Items.GOLD_INGOT))
                .save(output, id.apply(CircuitsBlocks.MULTIPLIER));

        // Max
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MAX.get())
                .pattern("R R")
                .pattern("IEI")
                .pattern(" R ")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy(coreCriterion, has(core))
                .save(output, id.apply(CircuitsBlocks.MAX));

        // Min
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MIN.get())
                .pattern(" R ")
                .pattern("IEI")
                .pattern("R R")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy(coreCriterion, has(core))
                .save(output, id.apply(CircuitsBlocks.MIN));

        // SR Latch
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SR_LATCH.get())
                .pattern("RTR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('T', Items.REDSTONE_TORCH)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_redstone_torch", has(Items.REDSTONE_TORCH))
                .save(output, id.apply(CircuitsBlocks.SR_LATCH));

        // Clock
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CLOCK.get())
                .pattern("RKR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('K', Items.CLOCK)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_clock", has(Items.CLOCK))
                .save(output, id.apply(CircuitsBlocks.CLOCK));

        // Counter
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.COUNTER.get())
                .pattern("RPR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('P', Items.REPEATER)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_repeater", has(Items.REPEATER))
                .save(output, id.apply(CircuitsBlocks.COUNTER));

        // T Flip-Flop
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.T_FLIP_FLOP.get())
                .pattern("RLR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('L', Items.LEVER)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_lever", has(Items.LEVER))
                .save(output, id.apply(CircuitsBlocks.T_FLIP_FLOP));

        // Signal Comparator
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SIGNAL_COMPARATOR.get())
                .pattern("TCT")
                .pattern("IEI")
                .define('T', Items.REDSTONE_TORCH)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output, id.apply(CircuitsBlocks.SIGNAL_COMPARATOR));

        // Number Display
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NUMBER_DISPLAY.get())
                .pattern("RLR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('L', Items.REDSTONE_LAMP)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_redstone_lamp", has(Items.REDSTONE_LAMP))
                .save(output, id.apply(CircuitsBlocks.NUMBER_DISPLAY));

        // Circuit Wire
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CIRCUIT_WIRE.get(), 8)
                .pattern("RRR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_redstone", has(Items.REDSTONE))
                .save(output, id.apply(CircuitsBlocks.CIRCUIT_WIRE));

        // Wire Crossing
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.WIRE_CROSSING.get(), 2)
                .pattern(" W ")
                .pattern("WEW")
                .pattern(" W ")
                .define('W', CircuitsBlocks.CIRCUIT_WIRE.get())
                .define('E', core)
                .unlockedBy("has_circuit_wire", has(CircuitsBlocks.CIRCUIT_WIRE.get()))
                .save(output, id.apply(CircuitsBlocks.WIRE_CROSSING));
        // Memory Cell
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MEMORY_CELL.get())
                .pattern("RCR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.CHEST)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_chest", has(Items.CHEST))
                .save(output, id.apply(CircuitsBlocks.MEMORY_CELL));

        // Selector
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SELECTOR.get())
                .pattern("CRC")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output, id.apply(CircuitsBlocks.SELECTOR));

        // Delay
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.DELAY.get())
                .pattern("PRP")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('P', Items.REPEATER)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_repeater", has(Items.REPEATER))
                .save(output, id.apply(CircuitsBlocks.DELAY));

        // Pulse
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.PULSE.get())
                .pattern("ROR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('O', Items.OBSERVER)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_observer", has(Items.OBSERVER))
                .save(output, id.apply(CircuitsBlocks.PULSE));
        // Constant
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CONSTANT.get())
                .pattern("RBR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('B', Items.REDSTONE_BLOCK)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_redstone_block", has(Items.REDSTONE_BLOCK))
                .save(output, id.apply(CircuitsBlocks.CONSTANT));

        // Divider
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.DIVIDER.get())
                .pattern("RCR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.COPPER_INGOT)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output, id.apply(CircuitsBlocks.DIVIDER));

        // Randomizer
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.RANDOMIZER.get())
                .pattern("RDR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('D', Items.DROPPER)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_dropper", has(Items.DROPPER))
                .save(output, id.apply(CircuitsBlocks.RANDOMIZER));

        // Custom Chip
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CUSTOM_CHIP.get())
                .pattern("WGW")
                .pattern("GEG")
                .pattern("WGW")
                .define('W', CircuitsBlocks.CIRCUIT_WIRE.get())
                .define('G', Items.GOLD_INGOT)
                .define('E', core)
                .unlockedBy("has_circuit_wire", has(CircuitsBlocks.CIRCUIT_WIRE.get()))
                .save(output, id.apply(CircuitsBlocks.CUSTOM_CHIP));

        // Chip Packer
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CHIP_PACKER.get())
                .pattern(" GE")
                .pattern(" IG")
                .pattern("I  ")
                .define('G', Items.GOLD_INGOT)
                .define('I', Items.IRON_INGOT)
                .define('E', core)
                .unlockedBy("has_custom_chip", has(CircuitsBlocks.CUSTOM_CHIP.get()))
                .save(output, id.apply(CircuitsBlocks.CHIP_PACKER));
    }
}
