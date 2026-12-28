package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.content.blocks.chip.ChipCopyRecipe;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsRecipes;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

public class CircuitsRecipeProvider extends RecipeProvider {

    public CircuitsRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements);
    }

    @Override
    protected void buildRecipes() {
        SpecialRecipeBuilder.special(() -> ChipCopyRecipe.INSTANCE)
                .save(output, ResourceKey.create(Registries.RECIPE, CircuitsRecipes.CHIP_COPY.getId()));

        // NOT Gate
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NOT_GATE.get())
                .pattern("TIT")
                .define('T', Items.REDSTONE_TORCH)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_redstone_torch", has(Items.REDSTONE_TORCH))
                .save(output);

        // NAND Gate
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NAND_GATE.get())
                .pattern(" T ")
                .pattern("AIA")
                .define('T', Items.REDSTONE_TORCH)
                .define('A', CircuitsBlocks.AND_GATE.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_and_gate", has(CircuitsBlocks.AND_GATE.get()))
                .save(output);

        // NOR Gate
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NOR_GATE.get())
                .pattern(" T ")
                .pattern("OIO")
                .define('T', Items.REDSTONE_TORCH)
                .define('O', CircuitsBlocks.OR_GATE.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_or_gate", has(CircuitsBlocks.OR_GATE.get()))
                .save(output);

        // XNOR Gate
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.XNOR_GATE.get())
                .pattern(" T ")
                .pattern("XIX")
                .define('T', Items.REDSTONE_TORCH)
                .define('X', CircuitsBlocks.XOR_GATE.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_xor_gate", has(CircuitsBlocks.XOR_GATE.get()))
                .save(output);

        // AND Gate
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.AND_GATE.get())
                .pattern("RIR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(output);

        // OR Gate
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.OR_GATE.get())
                .pattern("RER")
                .pattern("III")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(output);

        // XOR Gate
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.XOR_GATE.get())
                .pattern("CEC")
                .pattern("I I")
                .define('C', Items.COMPARATOR)
                .define('E', Items.QUARTZ)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output);

        // Adder
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.ADDER.get())
                .pattern("RCR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output);

        // Subtractor
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SUBTRACTOR.get())
                .pattern("R R")
                .pattern("IEI")
                .pattern(" C ")
                .define('R', Items.REDSTONE)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output);

        // Multiplier
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MULTIPLIER.get())
                .pattern("RGR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('G', Items.GOLD_INGOT)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_gold", has(Items.GOLD_INGOT))
                .save(output);

        // Max
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MAX.get())
                .pattern("R R")
                .pattern("IEI")
                .pattern(" R ")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(output);

        // Min
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MIN.get())
                .pattern(" R ")
                .pattern("IEI")
                .pattern("R R")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(output);

        // SR Latch
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SR_LATCH.get())
                .pattern("RTR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('T', Items.REDSTONE_TORCH)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_redstone_torch", has(Items.REDSTONE_TORCH))
                .save(output);

        // Clock
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CLOCK.get())
                .pattern("RKR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('K', Items.CLOCK)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_clock", has(Items.CLOCK))
                .save(output);

        // Counter
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.COUNTER.get())
                .pattern("RPR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('P', Items.REPEATER)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_repeater", has(Items.REPEATER))
                .save(output);

        // T Flip-Flop
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.T_FLIP_FLOP.get())
                .pattern("RLR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('L', Items.LEVER)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_lever", has(Items.LEVER))
                .save(output);

        // Signal Comparator
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SIGNAL_COMPARATOR.get())
                .pattern("TCT")
                .pattern("IEI")
                .define('T', Items.REDSTONE_TORCH)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output);

        // Number Display
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.NUMBER_DISPLAY.get())
                .pattern("RLR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('L', Items.REDSTONE_LAMP)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_redstone_lamp", has(Items.REDSTONE_LAMP))
                .save(output);

        // Circuit Wire
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CIRCUIT_WIRE.get(), 8)
                .pattern("RRR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_redstone", has(Items.REDSTONE))
                .save(output);

        // Wire Crossing
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.WIRE_CROSSING.get(), 2)
                .pattern(" W ")
                .pattern("WEW")
                .pattern(" W ")
                .define('W', CircuitsBlocks.CIRCUIT_WIRE.get())
                .define('E', Items.QUARTZ)
                .unlockedBy("has_circuit_wire", has(CircuitsBlocks.CIRCUIT_WIRE.get()))
                .save(output);

        // Memory Cell
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.MEMORY_CELL.get())
                .pattern("RCR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.CHEST)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_chest", has(Items.CHEST))
                .save(output);

        // Selector
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.SELECTOR.get())
                .pattern("CRC")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.COMPARATOR)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output);

        // Delay
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.DELAY.get())
                .pattern("PRP")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('P', Items.REPEATER)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_repeater", has(Items.REPEATER))
                .save(output);

        // Pulse
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.PULSE.get())
                .pattern("ROR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('O', Items.OBSERVER)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_observer", has(Items.OBSERVER))
                .save(output);

        // Constant
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CONSTANT.get())
                .pattern("RBR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('B', Items.REDSTONE_BLOCK)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_redstone_block", has(Items.REDSTONE_BLOCK))
                .save(output);

        // Divider
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.DIVIDER.get())
                .pattern("RCR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('C', Items.COPPER_INGOT)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);

        // Randomizer
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.RANDOMIZER.get())
                .pattern("RDR")
                .pattern("IEI")
                .define('R', Items.REDSTONE)
                .define('D', Items.DROPPER)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_dropper", has(Items.DROPPER))
                .save(output);

        // Custom Chip
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CUSTOM_CHIP.get())
                .pattern("WGW")
                .pattern("GEG")
                .pattern("WGW")
                .define('W', CircuitsBlocks.CIRCUIT_WIRE.get())
                .define('G', Items.GOLD_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_circuit_wire", has(CircuitsBlocks.CIRCUIT_WIRE.get()))
                .save(output);

        // Chip Packer
        shaped(RecipeCategory.REDSTONE, CircuitsBlocks.CHIP_PACKER.get())
                .pattern(" GE")
                .pattern(" IG")
                .pattern("I  ")
                .define('G', Items.GOLD_INGOT)
                .define('I', Items.IRON_INGOT)
                .define('E', Items.QUARTZ)
                .unlockedBy("has_custom_chip", has(CircuitsBlocks.CUSTOM_CHIP.get()))
                .save(output);
    }
}
