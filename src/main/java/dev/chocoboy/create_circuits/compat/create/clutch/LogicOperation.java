package dev.chocoboy.create_circuits.compat.create.clutch;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;
import dev.chocoboy.create_circuits.CreateCircuits;

import java.util.Locale;

/** Saved by position, so only add new ones at the end. */
public enum LogicOperation implements INamedIconOptions {

    AND(AllIcons.I_WHITELIST_AND, (a, b) -> a && b),
    OR(AllIcons.I_WHITELIST_OR, (a, b) -> a || b),
    XOR(AllIcons.I_TUNNEL_SPLIT, (a, b) -> a != b),
    NAND(AllIcons.I_BLACKLIST, (a, b) -> !(a && b)),
    NOR(AllIcons.I_WHITELIST_NOT, (a, b) -> !(a || b)),
    XNOR(AllIcons.I_TUNNEL_SYNCHRONIZE, (a, b) -> a == b);

    @FunctionalInterface
    private interface Test {
        boolean test(boolean a, boolean b);
    }

    private final AllIcons icon;
    private final Test test;

    LogicOperation(AllIcons icon, Test test) {
        this.icon = icon;
        this.test = test;
    }

    public boolean test(boolean a, boolean b) {
        return test.test(a, b);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public AllIcons getIcon() {
        return icon;
    }

    @Override
    public String getTranslationKey() {
        return CreateCircuits.MOD_ID + ".logic_clutch." + id();
    }
}
