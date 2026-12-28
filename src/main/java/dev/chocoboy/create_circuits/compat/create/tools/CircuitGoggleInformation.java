package dev.chocoboy.create_circuits.compat.create.tools;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.base.SyncedBlockEntity;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBE;
import dev.chocoboy.create_circuits.content.blocks.wire.WireBlockEntity;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

public interface CircuitGoggleInformation extends GoggleLines {

    @Override
    default List<MutableComponent> getGoggleLines() {
        SyncedBlockEntity circuit = (SyncedBlockEntity) this;
        Block block = circuit.getBlockState().getBlock();
        if (circuit instanceof WireBlockEntity wire) return WireGoggles.lines(wire);
        if (circuit instanceof ChipBE chip) return ChipGoggles.lines(chip);
        if (circuit instanceof AbstractDeviceBE device) return DeviceGoggles.lines(device);
        SignalInputs inputs = circuit.getInputs();
        int output = circuit.getOutput();

        List<MutableComponent> lines = new ArrayList<>();
        lines.add(block.getName());
        if (block == CircuitsBlocks.SR_LATCH.get()) {
            lines.add(GoggleText.value("set", inputs.a()));
            lines.add(GoggleText.value("reset", inputs.b()));
            lines.add(GoggleText.value("stored", GoggleText.onOff(output > 0)));
        } else if (block == CircuitsBlocks.NOT_GATE.get()) {
            lines.add(GoggleText.value("input", inputs.a()));
        } else {
            lines.add(GoggleText.value("left_input", inputs.a()));
            lines.add(GoggleText.value("right_input", inputs.b()));
        }
        lines.add(GoggleText.value("output", output));
        lines.add(CircuitFormula.of(block, inputs, output).withStyle(ChatFormatting.GOLD));
        return lines;
    }
}
