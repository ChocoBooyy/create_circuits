package dev.chocoboy.create_circuits.infrastructure.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class CircuitsLangProvider extends LanguageProvider {

    public CircuitsLangProvider(PackOutput output) {
        super(output, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup.create_circuits", "Redstone Circuits");
        add("block.create_circuits.and_gate",  "AND Gate");
        add("block.create_circuits.or_gate",   "OR Gate");
        add("block.create_circuits.not_gate",  "NOT Gate");
        add("block.create_circuits.nand_gate", "NAND Gate");
        add("block.create_circuits.nor_gate",  "NOR Gate");
        add("block.create_circuits.xor_gate",  "XOR Gate");
        add("block.create_circuits.xnor_gate", "XNOR Gate");
        add("block.create_circuits.adder", "Adder");
        add("block.create_circuits.subtractor", "Subtractor");
        add("block.create_circuits.multiplier", "Multiplier");
        add("block.create_circuits.max", "Max");
        add("block.create_circuits.min", "Min");
        add("block.create_circuits.sr_latch", "SR Latch");
        add("block.create_circuits.clock", "Clock");
        add("block.create_circuits.counter", "Counter");
        add("block.create_circuits.t_flip_flop", "T Flip-Flop");
        add("block.create_circuits.signal_comparator", "Signal Comparator");
        add("block.create_circuits.number_display", "Number Display");
        add("block.create_circuits.circuit_wire", "Circuit Wire");
        add("block.create_circuits.wire_crossing", "Wire Crossing");
        add("block.create_circuits.memory_cell", "Memory Cell");
        add("block.create_circuits.selector", "Selector");
        add("block.create_circuits.delay", "Delay");
        add("block.create_circuits.pulse", "Pulse");
        add("block.create_circuits.constant", "Constant");
        add("block.create_circuits.divider", "Divider");
        add("block.create_circuits.randomizer", "Randomizer");
        add("block.create_circuits.custom_chip", "Custom Chip");
        add("item.create_circuits.chip_packer", "Chip Packer");

        add("block.create_circuits.and_gate.tooltip", "Outputs 15 when both inputs are powered");
        add("block.create_circuits.or_gate.tooltip", "Outputs 15 when at least one input is powered");
        add("block.create_circuits.not_gate.tooltip", "Outputs 15 when its input is not powered");
        add("block.create_circuits.nand_gate.tooltip", "Outputs 15 unless both inputs are powered");
        add("block.create_circuits.nor_gate.tooltip", "Outputs 15 when neither input is powered");
        add("block.create_circuits.xor_gate.tooltip", "Outputs 15 when exactly one input is powered");
        add("block.create_circuits.xnor_gate.tooltip", "Outputs 15 when both inputs are powered or neither is");
        add("block.create_circuits.adder.tooltip", "Outputs the sum of both inputs, up to 15");
        add("block.create_circuits.subtractor.tooltip", "Outputs the left input minus the right input, down to 0");
        add("block.create_circuits.multiplier.tooltip", "Outputs the product of both inputs, up to 15");
        add("block.create_circuits.max.tooltip", "Outputs the stronger of its two inputs");
        add("block.create_circuits.min.tooltip", "Outputs the weaker of its two inputs");
        add("block.create_circuits.sr_latch.tooltip", "Remembers its state: left input turns it on, right input turns it off");
        add("block.create_circuits.clock.tooltip", "Outputs a steady pulse; click to change its period, power it to pause it");
        add("block.create_circuits.counter.tooltip", "Counts pulses on the left from 0 to 15, then starts over; the right input resets it");
        add("block.create_circuits.t_flip_flop.tooltip", "Every pulse on the input switches the output on or off");
        add("block.create_circuits.signal_comparator.tooltip", "Outputs 15 when the input is at least as strong as the value you set by clicking");
        add("block.create_circuits.number_display.tooltip", "Shows the strongest signal around it as a number from 0 to 15");
        add("block.create_circuits.circuit_wire.tooltip", "Carries the strongest signal without loss, through up to 1024 connected wires");
        add("block.create_circuits.wire_crossing.tooltip", "Lets two signals cross without mixing: north to south, and east to west");
        add("block.create_circuits.memory_cell.tooltip", "A pulse on the right stores the signal strength on the left, from 0 to 15");
        add("block.create_circuits.selector.tooltip", "Passes the left input on, or the right input while the back is powered");
        add("block.create_circuits.delay.tooltip", "Passes its input on later, at the same strength; click to change the delay");
        add("block.create_circuits.pulse.tooltip", "Turns on for 2 ticks when its input turns on, however long it stays on");
        add("block.create_circuits.constant.tooltip", "Always outputs the value you set by clicking");
        add("block.create_circuits.divider.tooltip", "Divides the left input by the right input; click to output the remainder instead");
        add("block.create_circuits.randomizer.tooltip", "Every pulse on the input picks a random value from 0 to 15");
        add("block.create_circuits.custom_chip.tooltip", "Holds a whole circuit of up to 8 by 8 blocks, packed with a Chip Packer");
        add("item.create_circuits.chip_packer.tooltip", "Click two opposite corners of a circuit to copy it into a blank Custom Chip; sneak to start over");

        add("create_circuits.setting.period", "Period: %s ticks");
        add("create_circuits.setting.threshold", "Threshold: %s");
        add("create_circuits.setting.delay", "Delay: %s ticks");
        add("create_circuits.setting.constant", "Value: %s");
        add("create_circuits.setting.divider", "Mode: %s");
        add("create_circuits.divider.quotient", "Quotient");
        add("create_circuits.divider.remainder", "Remainder");

        addChipTexts();
    }

    private void addChipTexts() {
        add("create_circuits.chip.side.front", "front");
        add("create_circuits.chip.side.back", "back");
        add("create_circuits.chip.side.left", "left");
        add("create_circuits.chip.side.right", "right");
        add("create_circuits.chip.blank", "Blank");
        add("create_circuits.chip.size", "Blocks inside: %s");
        add("create_circuits.chip.inputs", "Inputs: %s");
        add("create_circuits.chip.outputs", "Outputs: %s");
        add("create_circuits.chip.corner", "First corner set. Click the opposite corner");
        add("create_circuits.chip.cleared", "Selection cleared");
        add("create_circuits.chip.packed", "Packed %s blocks");
        add("create_circuits.chip.error.too_large", "Too far apart: a chip holds one layer of up to %s by %s blocks. This is the new first corner");
        add("create_circuits.chip.error.cannot_pack", "%s cannot go into a chip");
        add("create_circuits.chip.error.empty", "There is no circuit between these corners");
        add("create_circuits.chip.error.no_connections", "Nothing goes in or out. Leave the levers, lamps or wires around the circuit in place");
        add("create_circuits.chip.error.conflict", "Different signals cross the %s side. A chip has one connection on each side");
        add("create_circuits.chip.error.unclear", "The wire on the %s side could be an input or an output. Put a lever or a lamp there");
        add("create_circuits.chip.error.no_blank", "You need a blank Custom Chip");
    }
}
