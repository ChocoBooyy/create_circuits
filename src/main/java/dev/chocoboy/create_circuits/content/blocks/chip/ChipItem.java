package dev.chocoboy.create_circuits.content.blocks.chip;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.registry.CircuitBlockItem;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class ChipItem extends CircuitBlockItem {

    public static final ResourceLocation PACKED = CreateCircuits.asResource("packed");

    public ChipItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        ChipDesign design = stack.get(CircuitsComponents.CHIP_DESIGN.get());
        if (design == null) {
            tooltip.add(text("blank").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(text("size", design.size()).withStyle(ChatFormatting.GOLD));
        addSides(tooltip, design, false);
        addSides(tooltip, design, true);
    }

    private static void addSides(List<Component> tooltip, ChipDesign design, boolean outputs) {
        MutableComponent sides = listSides(design, outputs);
        if (sides != null) tooltip.add(text(outputs ? "outputs" : "inputs", sides).withStyle(ChatFormatting.GOLD));
    }

    static MutableComponent listSides(ChipDesign design, boolean outputs) {
        MutableComponent list = null;
        Direction side = design.facing();
        for (int i = 0; i < 4; i++) {
            if (design.hasPort(side) && design.isOutput(side) == outputs) {
                Component name = ChipBlock.sideName(side, design.facing());
                list = list == null ? name.copy() : list.append(", ").append(name);
            }
            side = side.getClockWise();
        }
        return list;
    }

    static MutableComponent text(String key, Object... args) {
        return Component.translatable(CreateCircuits.MOD_ID + ".chip." + key, args);
    }
}
