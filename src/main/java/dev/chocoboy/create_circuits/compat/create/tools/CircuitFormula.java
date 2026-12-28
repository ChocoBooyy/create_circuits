package dev.chocoboy.create_circuits.compat.create.tools;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;

import java.util.Map;

import static dev.chocoboy.create_circuits.compat.create.tools.GoggleText.onOff;
import static dev.chocoboy.create_circuits.compat.create.tools.GoggleText.text;

public final class CircuitFormula {

    @FunctionalInterface
    private interface Formula {
        MutableComponent write(int a, int b, int output);
    }

    private static final Map<Block, Formula> FORMULAS = Map.ofEntries(
        Map.entry(CircuitsBlocks.AND_GATE.get(), gate("and")),
        Map.entry(CircuitsBlocks.OR_GATE.get(), gate("or")),
        Map.entry(CircuitsBlocks.NAND_GATE.get(), gate("nand")),
        Map.entry(CircuitsBlocks.NOR_GATE.get(), gate("nor")),
        Map.entry(CircuitsBlocks.XOR_GATE.get(), gate("xor")),
        Map.entry(CircuitsBlocks.XNOR_GATE.get(), gate("xnor")),
        Map.entry(CircuitsBlocks.NOT_GATE.get(), (a, b, out) -> text("formula.not", onOff(a > 0), onOff(out > 0))),
        Map.entry(CircuitsBlocks.ADDER.get(), (a, b, out) -> limited(a + " + " + b, a + b)),
        Map.entry(CircuitsBlocks.SUBTRACTOR.get(), (a, b, out) -> limited(a + " - " + b, a - b)),
        Map.entry(CircuitsBlocks.MULTIPLIER.get(), (a, b, out) -> limited(a + " × " + b, a * b)),
        Map.entry(CircuitsBlocks.MAX.get(), (a, b, out) -> text("formula.max", a, b, out)),
        Map.entry(CircuitsBlocks.MIN.get(), (a, b, out) -> text("formula.min", a, b, out)),
        Map.entry(CircuitsBlocks.SR_LATCH.get(), CircuitFormula::latch));

    private CircuitFormula() {}

    public static MutableComponent of(Block circuit, SignalInputs inputs, int output) {
        return FORMULAS.get(circuit).write(inputs.a(), inputs.b(), output);
    }

    private static Formula gate(String name) {
        return (a, b, out) -> text("formula." + name, onOff(a > 0), onOff(b > 0), onOff(out > 0));
    }

    private static MutableComponent limited(String sum, int result) {
        MutableComponent formula = Component.literal(sum + " = " + result);
        if (result > 15) return text("formula.capped", formula);
        if (result < 0) return text("formula.floored", formula);
        return formula;
    }

    private static MutableComponent latch(int set, int reset, int output) {
        if (set > 0 && reset > 0) return text("formula.latch_both");
        if (set > 0) return text("formula.latch_set");
        if (reset > 0) return text("formula.latch_reset");
        return text("formula.latch_stored", onOff(output > 0));
    }
}
