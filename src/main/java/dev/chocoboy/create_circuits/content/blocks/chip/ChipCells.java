package dev.chocoboy.create_circuits.content.blocks.chip;

import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerMode;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.not.NotGateBlock;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.content.blocks.timing.pulse.PulseBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.util.DirectionHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

final class ChipCells {

    private ChipCells() {}

    @FunctionalInterface
    private interface Factory {
        ChipCell create(ChipSimulation chip, int index, Direction facing, int setting);
    }

    private static final Map<Supplier<? extends Block>, Factory> FACTORIES = Map.ofEntries(
        Map.entry(CircuitsBlocks.CIRCUIT_WIRE, (chip, index, facing, setting) -> new ChipWireCell(chip, index, false)),
        Map.entry(CircuitsBlocks.WIRE_CROSSING, (chip, index, facing, setting) -> new ChipWireCell(chip, index, true)),
        Map.entry(CircuitsBlocks.SR_LATCH, (chip, index, facing, setting) -> new Latch(chip, index, facing)),
        Map.entry(CircuitsBlocks.CLOCK, Clock::new),
        Map.entry(CircuitsBlocks.DELAY, Delay::new),
        Map.entry(CircuitsBlocks.PULSE, (chip, index, facing, setting) -> new Pulse(chip, index, facing)),
        Map.entry(CircuitsBlocks.COUNTER, (chip, index, facing, setting) -> new Counter(chip, index, facing)),
        Map.entry(CircuitsBlocks.T_FLIP_FLOP, (chip, index, facing, setting) -> new Toggle(chip, index, facing)),
        Map.entry(CircuitsBlocks.MEMORY_CELL, (chip, index, facing, setting) -> new Memory(chip, index, facing)),
        Map.entry(CircuitsBlocks.RANDOMIZER, (chip, index, facing, setting) -> new Randomizer(chip, index, facing)),
        Map.entry(CircuitsBlocks.SIGNAL_COMPARATOR, (chip, index, facing, setting) ->
            new Direct(chip, index, facing, cell -> cell.back() >= Math.max(1, setting) ? 15 : 0)),
        Map.entry(CircuitsBlocks.DIVIDER, (chip, index, facing, setting) -> {
            DividerMode mode = DividerMode.values()[setting % DividerMode.values().length];
            return new Direct(chip, index, facing, cell -> mode.compute(cell.left(), cell.right()));
        }),
        Map.entry(CircuitsBlocks.SELECTOR, (chip, index, facing, setting) ->
            new Direct(chip, index, facing, cell -> cell.back() > 0 ? cell.right() : cell.left())),
        Map.entry(CircuitsBlocks.CONSTANT, (chip, index, facing, setting) -> new Direct(chip, index, facing, cell -> setting)),
        Map.entry(CircuitsBlocks.NUMBER_DISPLAY, (chip, index, facing, setting) -> new Display(chip, index, facing)));

    static ChipCell create(ChipSimulation chip, int index, Block block, Direction facing, int setting) {
        for (var entry : FACTORIES.entrySet()) {
            if (entry.getKey().get() == block) return entry.getValue().create(chip, index, facing, setting);
        }
        return new Gate(chip, index, facing, (AbstractSignalBlock) block);
    }

    private abstract static class Circuit extends ChipCell {

        Circuit(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        int left() {
            return chip.read(this, DirectionHelper.getRight(facing));
        }

        int right() {
            return chip.read(this, DirectionHelper.getLeft(facing));
        }

        int back() {
            return chip.read(this, facing);
        }
    }

    private static final class Gate extends Circuit {

        private final AbstractSignalBlock block;
        private int shownInputs;

        Gate(ChipSimulation chip, int index, Direction facing, AbstractSignalBlock block) {
            super(chip, index, facing);
            this.block = block;
        }

        @Override
        boolean hasMemory() {
            return false;
        }

        private int inputA() {
            return block instanceof NotGateBlock ? back() : left();
        }

        private int inputB() {
            return block instanceof NotGateBlock ? 0 : right();
        }

        @Override
        void onPlaced() {
            onNeighborChanged();
            chip.updateNeighborsOf(this);
        }

        @Override
        void onNeighborChanged() {
            int inputs = (inputA() > 0 ? 1 : 0) | (inputB() > 0 ? 2 : 0);
            if (inputs != shownInputs) {
                shownInputs = inputs;
                onNeighborChanged();
                chip.updateNeighborsOf(this);
            }
            int next = clampSignal(block.compute(inputA(), inputB()));
            if (next != output) {
                if (mustWait()) return;
                output = next;
                countChange();
                chip.updateNeighborsOf(this);
            }
        }

        @Override
        int[] save() {
            return new int[] {output, shownInputs};
        }

        @Override
        void load(int[] data) {
            super.load(data);
            shownInputs = data[1] & 3;
        }
    }

    private abstract static class Device extends Circuit {

        Device(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        void onPlacedAlone() {
            onNeighborChanged();
        }

        @Override
        final void onPlaced() {
            onPlacedAlone();
            chip.updateOutputSide(this);
        }

        void setOutput(int value) {
            int next = clampSignal(value);
            if (next == output) return;
            output = next;
            countChange();
            chip.updateNeighborsOf(this);
            chip.updateOutputSide(this);
        }
    }

    private static final class Direct extends Device {

        private final ToIntFunction<Direct> formula;

        Direct(ChipSimulation chip, int index, Direction facing, ToIntFunction<Direct> formula) {
            super(chip, index, facing);
            this.formula = formula;
        }

        @Override
        boolean hasMemory() {
            return false;
        }

        @Override
        void onNeighborChanged() {
            setOutput(formula.applyAsInt(this));
        }
    }

    private static final class Display extends ChipCell {

        Display(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        @Override
        boolean hasMemory() {
            return false;
        }

        @Override
        void onPlaced() {}

        @Override
        void onNeighborChanged() {}
    }

    private static final class Clock extends Device {

        private final int period;

        Clock(ChipSimulation chip, int index, Direction facing, int setting) {
            super(chip, index, facing);
            this.period = ClockBE.PERIODS.contains(setting) ? setting : ClockBE.DEFAULT_PERIOD;
        }

        @Override
        void onNeighborChanged() {
            if (back() > 0) {
                chip.cancelTick(this);
                setOutput(0);
            } else if (!chip.hasTick(this)) {
                chip.schedule(this, 1);
            }
        }

        @Override
        void tick() {
            if (back() > 0) {
                setOutput(0);
                return;
            }
            chip.cancelTick(this);
            chip.schedule(this, period / 2);
            setOutput(output > 0 ? 0 : 15);
        }
    }

    private static final class Delay extends Device {

        private record Change(int strength, int ticks) {}

        private final int delay;
        private final Deque<Change> pending = new ArrayDeque<>();
        private long firstDue;

        Delay(ChipSimulation chip, int index, Direction facing, int setting) {
            super(chip, index, facing);
            this.delay = DelayBE.DELAYS.contains(setting) ? setting : DelayBE.DEFAULT_DELAY;
        }

        @Override
        void onNeighborChanged() {
            int strength = back();
            if (!pending.isEmpty() && !chip.hasTick(this) && !chip.isDue(this)) scheduleFirst();
            if (strength == lastStrength()) return;

            if (pending.isEmpty()) {
                pending.add(new Change(strength, delay));
                scheduleFirst();
                return;
            }
            int wait = delay - ticksUntilLast();
            if (wait > 0) {
                pending.add(new Change(strength, wait));
                return;
            }
            Change replaced = pending.removeLast();
            if (strength != lastStrength()) {
                pending.add(new Change(strength, replaced.ticks()));
            } else if (pending.isEmpty()) {
                chip.cancelTick(this);
            }
        }

        @Override
        void tick() {
            if (pending.isEmpty()) return;
            int strength = pending.removeFirst().strength();
            if (!pending.isEmpty()) scheduleFirst();
            setOutput(strength);
        }

        private void scheduleFirst() {
            int wait = pending.getFirst().ticks();
            firstDue = chip.now() + wait;
            chip.cancelTick(this);
            chip.schedule(this, wait);
        }

        private int lastStrength() {
            return pending.isEmpty() ? output : pending.getLast().strength();
        }

        private int ticksUntilFirst() {
            return (int) Math.clamp(firstDue - chip.now(), 0, pending.getFirst().ticks());
        }

        private int ticksUntilLast() {
            int ticks = ticksUntilFirst() - pending.getFirst().ticks();
            for (Change change : pending) ticks += change.ticks();
            return ticks;
        }

        /** The output, then strength and ticks of each change. */
        @Override
        int[] save() {
            int[] saved = new int[1 + pending.size() * 2];
            saved[0] = output;
            int i = 1;
            for (Change change : pending) {
                saved[i] = change.strength();
                saved[i + 1] = i == 1 ? Math.max(1, ticksUntilFirst()) : change.ticks();
                i += 2;
            }
            return saved;
        }

        @Override
        void load(int[] data) {
            super.load(data);
            pending.clear();
            // A change always takes at least one tick
            for (int i = 1; i + 1 < data.length && data[i + 1] > 0 && pending.size() < delay; i += 2) {
                pending.add(new Change(clampSignal(data[i]), Math.min(data[i + 1], delay)));
            }
            if (!pending.isEmpty()) firstDue = chip.now() + pending.getFirst().ticks();
        }
    }

    private static final class Latch extends Circuit {

        private int shown;

        Latch(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        @Override
        void onPlaced() {
            chip.schedule(this, 1);
            chip.updateNeighborsOf(this);
        }

        @Override
        void onNeighborChanged() {
            chip.schedule(this, 1);
        }

        @Override
        void tick() {
            int set = left();
            int reset = right();
            int next = reset > 0 ? 0 : set > 0 ? 15 : output;
            if (next != output) {
                output = next;
                chip.updateNeighborsOf(this);
            }
            int look = (left() > 0 ? 1 : 0) | (right() > 0 ? 2 : 0) | (output > 0 ? 4 : 0);
            if (look != shown) {
                shown = look;
                chip.schedule(this, 1);
                chip.updateNeighborsOf(this);
                chip.updateNeighborsOf(this);
            }
        }

        @Override
        int[] save() {
            return new int[] {output, shown};
        }

        @Override
        void load(int[] data) {
            super.load(data);
            shown = data[1] & 7;
        }
    }

    private abstract static class EdgeTriggered extends Device {

        private boolean wasOn;

        EdgeTriggered(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        abstract void onInputs(boolean triggered);

        int trigger() {
            return back();
        }

        @Override
        void onNeighborChanged() {
            onInputs(rememberInput());
        }

        @Override
        void onPlacedAlone() {
            rememberInput();
            onInputs(false);
        }

        private boolean rememberInput() {
            boolean on = trigger() > 0;
            boolean turnedOn = on && !wasOn;
            wasOn = on;
            return turnedOn;
        }

        @Override
        int[] save() {
            return new int[] {output, wasOn ? 1 : 0};
        }

        @Override
        void load(int[] data) {
            super.load(data);
            wasOn = data[1] != 0;
        }
    }

    private static final class Pulse extends EdgeTriggered {

        Pulse(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        @Override
        void onInputs(boolean triggered) {
            boolean starts = triggered && output == 0;
            if ((starts || output > 0) && !chip.hasTick(this)) chip.schedule(this, PulseBE.LENGTH);
            if (starts) setOutput(15);
        }

        @Override
        void tick() {
            setOutput(0);
        }
    }

    private static final class Counter extends EdgeTriggered {

        Counter(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        @Override
        int trigger() {
            return left();
        }

        @Override
        void onInputs(boolean triggered) {
            if (right() > 0) {
                setOutput(0);
            } else if (triggered) {
                setOutput((output + 1) % 16);
            }
        }
    }

    private static final class Toggle extends EdgeTriggered {

        Toggle(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        @Override
        void onInputs(boolean triggered) {
            if (triggered) setOutput(output > 0 ? 0 : 15);
        }
    }

    private static final class Memory extends EdgeTriggered {

        Memory(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        @Override
        int trigger() {
            return right();
        }

        @Override
        void onInputs(boolean triggered) {
            if (triggered) setOutput(left());
        }
    }

    private static final class Randomizer extends EdgeTriggered {

        Randomizer(ChipSimulation chip, int index, Direction facing) {
            super(chip, index, facing);
        }

        @Override
        void onInputs(boolean triggered) {
            if (triggered) setOutput(chip.random.nextInt(16));
        }
    }
}
