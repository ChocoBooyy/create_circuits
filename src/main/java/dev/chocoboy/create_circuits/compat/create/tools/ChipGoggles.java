package dev.chocoboy.create_circuits.compat.create.tools;

import dev.chocoboy.create_circuits.content.blocks.chip.ChipBE;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipSide;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

final class ChipGoggles {

    private ChipGoggles() {}

    static List<MutableComponent> lines(ChipBE chip) {
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(chip.getName().copy());
        if (chip.getDesign() == null) {
            lines.add(GoggleText.text("chip_blank").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        addSides(lines, chip, false);
        addSides(lines, chip, true);
        lines.add(GoggleText.text("chip_size", chip.getDesign().size()).withStyle(ChatFormatting.GOLD));
        return lines;
    }

    private static void addSides(List<MutableComponent> lines, ChipBE chip, boolean outputs) {
        BlockState state = chip.getBlockState();
        Direction facing = state.getValue(ChipBlock.FACING);
        Direction side = facing;
        for (int i = 0; i < 4; i++) {
            ChipSide use = ChipBlock.getSide(state, side);
            if (outputs ? use.isOutput() : use.isInput()) {
                lines.add(GoggleText.text(outputs ? "chip_output" : "chip_input", ChipBlock.sideName(side, facing),
                    Component.literal(String.valueOf(chip.getSignal(side))).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY));
            }
            side = side.getClockWise();
        }
    }
}
