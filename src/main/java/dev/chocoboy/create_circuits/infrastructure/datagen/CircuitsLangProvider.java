package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class CircuitsLangProvider extends LanguageProvider {

    public CircuitsLangProvider(PackOutput output) {
        super(output, CreateCircuits.MOD_ID, "en_us");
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

        add("block.create_circuits.kinetic_threshold", "Kinetic Threshold");
        add("block.create_circuits.kinetic_threshold.tooltip", "Outputs 15 when a machine reaches the speed or stress you set");
        add("create_circuits.kinetic_threshold.title", "Output When at Least");
        add("create_circuits.kinetic_threshold.speed", "Speed");
        add("create_circuits.kinetic_threshold.stress", "Stress");
        add("create_circuits.kinetic_threshold.rpm", "%s RPM");
        add("create_circuits.kinetic_threshold.percent", "%s%% of capacity");

        add("block.create_circuits.logic_clutch", "Logic Clutch");
        add("block.create_circuits.logic_clutch.tooltip", "Connects its shaft while its two redstone inputs fulfil the operation you set");
        add("create_circuits.logic_clutch.title", "Connect When");
        add("create_circuits.logic_clutch.and", "AND: both inputs on");
        add("create_circuits.logic_clutch.or", "OR: at least one input on");
        add("create_circuits.logic_clutch.xor", "XOR: exactly one input on");
        add("create_circuits.logic_clutch.nand", "NAND: not both inputs on");
        add("create_circuits.logic_clutch.nor", "NOR: no input on");
        add("create_circuits.logic_clutch.xnor", "XNOR: both inputs the same");

        add("create_circuits.setting.period", "Period: %s ticks");
        add("create_circuits.setting.threshold", "Threshold: %s");
        add("create_circuits.setting.delay", "Delay: %s ticks");
        add("create_circuits.setting.constant", "Value: %s");
        add("create_circuits.setting.divider", "Mode: %s");
        add("create_circuits.divider.quotient", "Quotient");
        add("create_circuits.divider.remainder", "Remainder");

        addGoggleTexts();
        addChipTexts();
        add("create_circuits.display_source.circuit_output", "Circuit Output");

        CreateCompat.providePonderLang(this::add);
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
        add("create_circuits.goggles.chip_input", "Input %s: %s");
        add("create_circuits.goggles.chip_output", "Output %s: %s");
        add("create_circuits.goggles.chip_size", "%s blocks inside");
        add("create_circuits.goggles.chip_blank", "Blank: use a Chip Packer");
    }

    private void addGoggleTexts() {
        add("create_circuits.goggles.on", "On");
        add("create_circuits.goggles.off", "Off");
        add("create_circuits.goggles.input", "Input: %s");
        add("create_circuits.goggles.left_input", "Left input: %s");
        add("create_circuits.goggles.right_input", "Right input: %s");
        add("create_circuits.goggles.output", "Output: %s");
        add("create_circuits.goggles.set", "Set (left): %s");
        add("create_circuits.goggles.reset", "Reset (right): %s");
        add("create_circuits.goggles.stored", "Stored: %s");
        add("create_circuits.goggles.formula.and", "%s AND %s = %s");
        add("create_circuits.goggles.formula.or", "%s OR %s = %s");
        add("create_circuits.goggles.formula.not", "NOT %s = %s");
        add("create_circuits.goggles.formula.nand", "%s NAND %s = %s");
        add("create_circuits.goggles.formula.nor", "%s NOR %s = %s");
        add("create_circuits.goggles.formula.xor", "%s XOR %s = %s");
        add("create_circuits.goggles.formula.xnor", "%s XNOR %s = %s");
        add("create_circuits.goggles.formula.max", "max(%s, %s) = %s");
        add("create_circuits.goggles.formula.min", "min(%s, %s) = %s");
        add("create_circuits.goggles.formula.capped", "%s, capped at 15");
        add("create_circuits.goggles.formula.floored", "%s, raised to 0");
        add("create_circuits.goggles.formula.latch_set", "Set: turned on");
        add("create_circuits.goggles.formula.latch_reset", "Reset: turned off");
        add("create_circuits.goggles.formula.latch_both", "Both inputs on: Reset wins");
        add("create_circuits.goggles.formula.latch_stored", "No input: stays %s");
        add("create_circuits.goggles.north_input", "North input: %s");
        add("create_circuits.goggles.south_input", "South input: %s");
        add("create_circuits.goggles.east_input", "East input: %s");
        add("create_circuits.goggles.west_input", "West input: %s");
        add("create_circuits.goggles.shaft", "Shaft: %s");
        add("create_circuits.goggles.connected", "Connected");
        add("create_circuits.goggles.disconnected", "Disconnected");
        add("create_circuits.goggles.signal", "Signal: %s");
        add("create_circuits.goggles.north_south", "North to south: %s");
        add("create_circuits.goggles.east_west", "East to west: %s");
        add("create_circuits.goggles.period", "Period: %s");
        add("create_circuits.goggles.ticks", "%s ticks");
        add("create_circuits.goggles.count_input", "Count (left): %s");
        add("create_circuits.goggles.formula.counter", "%s, the next pulse makes %s");
        add("create_circuits.goggles.formula.counter_reset", "Held at 0 by the reset input");
        add("create_circuits.goggles.formula.toggle", "The next pulse turns it %s");
        add("create_circuits.goggles.formula.display", "Shows its strongest side");
        add("create_circuits.goggles.formula.clock_running", "On for %s ticks, off for %s");
        add("create_circuits.goggles.formula.clock_paused", "Paused by its input");
        add("create_circuits.goggles.value_input", "Value (left): %s");
        add("create_circuits.goggles.store", "Store (right): %s");
        add("create_circuits.goggles.formula.cell", "The next pulse stores %s");
        add("create_circuits.goggles.control", "Control (back): %s");
        add("create_circuits.goggles.formula.selector_left", "Control off: passes the left input");
        add("create_circuits.goggles.formula.selector_right", "Control on: passes the right input");
        add("create_circuits.goggles.delay", "Delay: %s");
        add("create_circuits.goggles.formula.delay", "Passes its input on after %s ticks");
        add("create_circuits.goggles.formula.pulse", "Turns on for %s ticks when its input turns on");
        add("create_circuits.goggles.speed", "Speed: %s");
        add("create_circuits.goggles.stress", "Stress: %s");
        add("create_circuits.goggles.threshold", "Threshold: %s");
        add("create_circuits.goggles.rpm", "%s RPM");
        add("create_circuits.goggles.percent", "%s%%");
        add("create_circuits.goggles.formula.reached", "%s is at least %s: On");
        add("create_circuits.goggles.formula.not_reached", "%s is below %s: Off");
        add("create_circuits.goggles.formula.constant", "Always outputs %s");
        add("create_circuits.goggles.divider_mode", "Mode: %s");
        add("create_circuits.goggles.formula.remainder", "%s mod %s = %s");
        add("create_circuits.goggles.formula.divide_by_zero", "Dividing by 0 gives 0");
        add("create_circuits.goggles.formula.randomizer", "The next pulse picks a new value");
    }
}
