package dev.chocoboy.create_circuits.content.blocks.chip;

import com.mojang.serialization.MapCodec;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class ChipCopyRecipe extends CustomRecipe {

    public static final ChipCopyRecipe INSTANCE = new ChipCopyRecipe();
    public static final RecipeSerializer<ChipCopyRecipe> SERIALIZER =
        new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

    private ChipCopyRecipe() {}

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !copy(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return copy(input);
    }

    private static ItemStack copy(CraftingInput input) {
        ItemStack packed = ItemStack.EMPTY;
        int chips = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            if (!stack.is(CircuitsBlocks.CUSTOM_CHIP.asItem())) return ItemStack.EMPTY;
            chips++;
            if (stack.has(CircuitsComponents.CHIP_DESIGN.get())) {
                if (!packed.isEmpty()) return ItemStack.EMPTY;
                packed = stack;
            }
        }
        return chips < 2 || packed.isEmpty() ? ItemStack.EMPTY : packed.copyWithCount(chips);
    }

    @Override
    public RecipeSerializer<ChipCopyRecipe> getSerializer() {
        return SERIALIZER;
    }
}
