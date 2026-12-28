package dev.chocoboy.create_circuits.compat.create.tools;

import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerBE;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerMode;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.comparison.comparator.SignalComparatorBE;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBE;
import dev.chocoboy.create_circuits.content.blocks.logic.selector.SelectorBE;
import dev.chocoboy.create_circuits.content.blocks.memory.cell.MemoryCellBE;
import dev.chocoboy.create_circuits.content.blocks.memory.counter.CounterBE;
import dev.chocoboy.create_circuits.content.blocks.memory.toggle.TFlipFlopBE;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.content.blocks.timing.pulse.PulseBE;
import dev.chocoboy.create_circuits.content.blocks.values.constant.ConstantBE;
import dev.chocoboy.create_circuits.content.blocks.values.randomizer.RandomizerBE;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

import static dev.chocoboy.create_circuits.compat.create.tools.GoggleText.onOff;
import static dev.chocoboy.create_circuits.compat.create.tools.GoggleText.text;
import static dev.chocoboy.create_circuits.compat.create.tools.GoggleText.value;

final class DeviceGoggles {

    private DeviceGoggles() {}

    static List<MutableComponent> lines(AbstractDeviceBE device) {
        SignalInputs inputs = device.getInputs();
        int output = device.getOutput();
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(device.getBlockState().getBlock().getName());
        MutableComponent state = switch (device) {
            case ClockBE clock -> {
                lines.add(value("input", inputs.a()));
                lines.add(value("period", text("ticks", clock.getPeriod())));
                yield inputs.a() > 0 ? text("formula.clock_paused")
                    : text("formula.clock_running", clock.getPeriod() / 2, clock.getPeriod() / 2);
            }
            case CounterBE counter -> {
                lines.add(value("count_input", inputs.a()));
                lines.add(value("reset", inputs.b()));
                yield inputs.b() > 0 ? text("formula.counter_reset") : text("formula.counter", output, (output + 1) % 16);
            }
            case TFlipFlopBE toggle -> {
                lines.add(value("input", inputs.a()));
                lines.add(value("stored", onOff(output > 0)));
                yield text("formula.toggle", onOff(output == 0));
            }
            case SignalComparatorBE comparator -> {
                lines.add(value("input", inputs.a()));
                lines.add(value("threshold", comparator.getThreshold()));
                yield text(output > 0 ? "formula.reached" : "formula.not_reached", inputs.a(), comparator.getThreshold());
            }
            case NumberDisplayBE display -> {
                lines.add(value("input", inputs.a()));
                yield text("formula.display");
            }
            case MemoryCellBE cell -> {
                lines.add(value("value_input", inputs.a()));
                lines.add(value("store", inputs.b()));
                yield text("formula.cell", inputs.a());
            }
            case SelectorBE selector -> {
                lines.add(value("left_input", inputs.a()));
                lines.add(value("right_input", inputs.b()));
                lines.add(value("control", inputs.control()));
                yield text(inputs.control() > 0 ? "formula.selector_right" : "formula.selector_left");
            }
            case DelayBE delay -> {
                lines.add(value("input", inputs.a()));
                lines.add(value("delay", text("ticks", delay.getDelay())));
                yield text("formula.delay", delay.getDelay());
            }
            case PulseBE pulse -> {
                lines.add(value("input", inputs.a()));
                yield text("formula.pulse", PulseBE.LENGTH);
            }
            case ConstantBE constant -> text("formula.constant", constant.getValue());
            case DividerBE divider -> {
                lines.add(value("left_input", inputs.a()));
                lines.add(value("right_input", inputs.b()));
                lines.add(value("divider_mode", divider.getMode().getDisplayName()));
                if (inputs.b() == 0) yield text("formula.divide_by_zero");
                yield divider.getMode() == DividerMode.REMAINDER
                    ? text("formula.remainder", inputs.a(), inputs.b(), output)
                    : Component.literal(inputs.a() + " ÷ " + inputs.b() + " = " + output);
            }
            case RandomizerBE randomizer -> {
                lines.add(value("input", inputs.a()));
                yield text("formula.randomizer");
            }
            default -> throw new IllegalArgumentException("No goggle text for " + device);
        };
        if (!(device instanceof NumberDisplayBE)) lines.add(value("output", output));
        lines.add(state.withStyle(ChatFormatting.GOLD));
        return lines;
    }
}
