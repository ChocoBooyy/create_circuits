package dev.chocoboy.create_circuits.content.blocks.arithmetic.divider;

import dev.chocoboy.create_circuits.CreateCircuits;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

/** The names are saved in worlds. */
public enum DividerMode implements StringRepresentable {
    QUOTIENT("quotient"),
    REMAINDER("remainder");

    private static final EnumCodec<DividerMode> CODEC = StringRepresentable.fromEnum(DividerMode::values);

    private final String name;

    DividerMode(String name) {
        this.name = name;
    }

    public int compute(int a, int b) {
        if (b == 0) return 0;
        return this == QUOTIENT ? a / b : a % b;
    }

    public DividerMode next(int direction) {
        return values()[Math.floorMod(ordinal() + direction, values().length)];
    }

    public MutableComponent getDisplayName() {
        return Component.translatable(CreateCircuits.MOD_ID + ".divider." + name);
    }

    static DividerMode byName(String name) {
        return CODEC.byName(name, QUOTIENT);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
