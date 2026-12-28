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

        CreateCompat.providePonderLang(this::add);
    }
}
