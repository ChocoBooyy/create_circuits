package dev.chocoboy.create_circuits.content.blocks.chip;

import net.minecraft.util.StringRepresentable;

public enum ChipSide implements StringRepresentable {
    NONE("none"),
    INPUT_OFF("input_off"),
    INPUT_ON("input_on"),
    OUTPUT_OFF("output_off"),
    OUTPUT_ON("output_on");

    private final String name;

    ChipSide(String name) {
        this.name = name;
    }

    static ChipSide of(boolean output, boolean on) {
        if (output) return on ? OUTPUT_ON : OUTPUT_OFF;
        return on ? INPUT_ON : INPUT_OFF;
    }

    public boolean isInput() {
        return this == INPUT_OFF || this == INPUT_ON;
    }

    public boolean isOutput() {
        return this == OUTPUT_OFF || this == OUTPUT_ON;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
