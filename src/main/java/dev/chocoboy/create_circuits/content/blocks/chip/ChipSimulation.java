package dev.chocoboy.create_circuits.content.blocks.chip;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Stream;

/** Must match the update and tick order of the game exactly. */
final class ChipSimulation {

    /** Same order as the game. */
    private static final Direction[] UPDATE_ORDER = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};

    /** Same limit as the game. */
    private static final int MAX_UPDATES = 1_000_000;

    private static final int MAX_START_ROUNDS = 100;

    private static final int MAX_WAIT = 200;

    private static final String CELLS = "Cells";
    private static final String TICKS = "Ticks";
    private static final String HELD = "Held";

    private record Lane(ChipWireCell wire, Direction.Axis axis) {}

    private record ScheduledTick(ChipCell cell, long due, long order) {}

    private static final class Update {
        final int x;
        final int z;
        final boolean single;
        int next;

        Update(int x, int z, boolean single) {
            this.x = x;
            this.z = z;
            this.single = single;
        }
    }

    final RandomSource random;
    private final ChipDesign design;
    private final ChipCell[] cells;
    private final int[] inputs = new int[4];

    private final Deque<Update> updates = new ArrayDeque<>();
    private final List<Update> addedUpdates = new ArrayList<>();
    private int updateCount;

    private Map<ChipCell, Long> held = new LinkedHashMap<>();

    private long now;
    private long nextOrder;
    private final List<ScheduledTick> ticks = new ArrayList<>();

    private Set<ChipWireCell> changedWires = new LinkedHashSet<>();
    private final Set<ChipWireCell> readyWires = new LinkedHashSet<>();
    private final Set<ChipWireCell> currentWires = new LinkedHashSet<>();

    ChipSimulation(ChipDesign design, RandomSource random) {
        this.design = design;
        this.random = random;
        this.cells = new ChipCell[design.cells().size()];
        for (int i = 0; i < cells.length; i++) {
            if (!design.isEmpty(i)) {
                cells[i] = ChipCells.create(this, i, design.block(i), design.cellFacing(i), design.setting(i));
            }
        }
    }

    /** Cells with a memory come last, so they don't count signals that are there from the start. */
    void start(int[] signals) {
        System.arraycopy(signals, 0, inputs, 0, inputs.length);
        placeAll(false);
        for (int i = 0; i < MAX_START_ROUNDS && hasWireWork(); i++) {
            passOnChangedWires();
            takeReadyWires();
            solveWires();
        }
        placeAll(true);
    }

    private void placeAll(boolean withMemory) {
        for (ChipCell cell : cells) {
            if (cell == null || cell.hasMemory() != withMemory) continue;
            cell.placed = true;
            cell.onPlaced();
            updateNeighborsOf(cell);
        }
    }

    private int x(ChipCell cell) {
        return cell.index % design.width();
    }

    private int z(ChipCell cell) {
        return cell.index / design.width();
    }

    @Nullable
    private ChipCell at(int x, int z) {
        if (x < 0 || z < 0 || x >= design.width() || z >= design.depth()) return null;
        ChipCell cell = cells[z * design.width() + x];
        return cell != null && cell.placed ? cell : null;
    }

    @Nullable
    private ChipCell beside(ChipCell cell, Direction side) {
        return at(x(cell) + side.getStepX(), z(cell) + side.getStepZ());
    }

    private int inputTo(ChipCell cell, Direction side) {
        return design.hasPort(side) && !design.isOutput(side) && design.portCell(side) == cell.index
            ? inputs[side.get2DDataValue()] : 0;
    }

    int read(ChipCell cell, Direction side) {
        ChipCell neighbor = beside(cell, side);
        return neighbor != null ? neighbor.readFrom(side.getOpposite()) : inputTo(cell, side);
    }

    int getOutput(Direction side) {
        return cells[design.portCell(side)].signalTo(side);
    }

    void setInput(Direction side, int strength) {
        inputs[side.get2DDataValue()] = strength;
        ChipCell cell = cells[design.portCell(side)];
        if (cell instanceof ChipWireCell wire) {
            // Same wire as the one outside, which changes at the end of this tick
            readyWires.add(wire);
        } else {
            update(new Update(x(cell), z(cell), true));
        }
    }

    void updateNeighborsOf(ChipCell cell) {
        update(new Update(x(cell), z(cell), false));
    }

    void updateOutputSide(ChipCell cell) {
        Direction side = cell.facing.getOpposite();
        update(new Update(x(cell) + side.getStepX(), z(cell) + side.getStepZ(), false));
    }

    private void update(Update update) {
        boolean running = updateCount > 0;
        if (updateCount++ < MAX_UPDATES) {
            if (running) {
                addedUpdates.add(update);
            } else {
                updates.push(update);
            }
        }
        if (!running) runUpdates();
    }

    private void runUpdates() {
        while (!updates.isEmpty() || !addedUpdates.isEmpty()) {
            for (int i = addedUpdates.size() - 1; i >= 0; i--) updates.push(addedUpdates.get(i));
            addedUpdates.clear();
            Update update = updates.peek();
            while (addedUpdates.isEmpty()) {
                if (!runNext(update)) {
                    updates.pop();
                    break;
                }
            }
        }
        updateCount = 0;
    }

    private boolean runNext(Update update) {
        ChipCell cell;
        if (update.single) {
            cell = at(update.x, update.z);
        } else {
            Direction side = UPDATE_ORDER[update.next++];
            cell = at(update.x + side.getStepX(), update.z + side.getStepZ());
        }
        if (cell != null) cell.react();
        return !update.single && update.next < UPDATE_ORDER.length;
    }

    void hold(ChipCell cell) {
        held.put(cell, now);
    }

    void runHeldCells() {
        Map<ChipCell, Long> waiting = held;
        held = new LinkedHashMap<>();
        waiting.forEach((cell, since) -> {
            if (since == now) {
                held.putIfAbsent(cell, since);
            } else {
                cell.react();
            }
        });
    }

    boolean hasWorkForNextTick() {
        return hasWireWork() || !held.isEmpty();
    }

    long now() {
        return now;
    }

    /** The game holds back ticks in chunks that stand still. */
    void advance(long time) {
        now += Math.min(time, Math.max(0, ticksUntilNext()));
    }

    void advanceToNextTick() {
        if (!ticks.isEmpty()) advance(Math.max(0, ticksUntilNext()));
    }

    long ticksUntilNext() {
        long next = Long.MAX_VALUE;
        for (ScheduledTick tick : ticks) next = Math.min(next, tick.due() - now);
        return next;
    }

    boolean hasTick(ChipCell cell) {
        return ticks.stream().anyMatch(tick -> tick.cell() == cell && tick.due() > now);
    }

    boolean isDue(ChipCell cell) {
        return ticks.stream().anyMatch(tick -> tick.cell() == cell && tick.due() <= now);
    }

    void schedule(ChipCell cell, int delay) {
        if (!hasTick(cell)) ticks.add(new ScheduledTick(cell, now + delay, nextOrder++));
    }

    void cancelTick(ChipCell cell) {
        if (hasTick(cell)) ticks.removeIf(tick -> tick.cell() == cell);
    }

    private static final Comparator<ScheduledTick> TICK_ORDER =
        Comparator.comparingLong(ScheduledTick::due).thenComparingLong(ScheduledTick::order);

    void runDueTicks() {
        while (true) {
            ScheduledTick next = ticks.stream().filter(tick -> tick.due() <= now).min(TICK_ORDER).orElse(null);
            if (next == null) return;
            ticks.remove(next);
            next.cell().tick();
        }
    }

    void onWireChanged(ChipWireCell wire) {
        changedWires.add(wire);
    }

    boolean hasWireWork() {
        return !changedWires.isEmpty() || !readyWires.isEmpty();
    }

    void passOnChangedWires() {
        readyWires.addAll(changedWires);
        changedWires = new LinkedHashSet<>();
    }

    /** Runs after the wires in the world and before any chip changes its outputs. */
    void takeReadyWires() {
        currentWires.addAll(readyWires);
        readyWires.clear();
    }

    /** Change all wires before updating the cells beside them. */
    void solveWires() {
        if (currentWires.isEmpty()) return;
        Set<Lane> solved = new HashSet<>();
        Map<ChipWireCell, int[]> results = new LinkedHashMap<>();
        for (ChipWireCell wire : currentWires) {
            for (Direction.Axis axis : wire.hasSeparateLanes()
                    ? new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z} : new Direction.Axis[] {Direction.Axis.Z}) {
                Lane start = new Lane(wire, axis);
                if (!solved.contains(start)) solveNetwork(start, solved, results);
            }
        }
        currentWires.clear();

        results.entrySet().removeIf(entry -> !entry.getKey().setPower(entry.getValue()));
        Set<ChipCell> told = new HashSet<>();
        results.keySet().forEach(wire -> {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                ChipCell neighbor = beside(wire, side);
                if (neighbor != null && !(neighbor instanceof ChipWireCell) && told.add(neighbor)) {
                    update(new Update(x(neighbor), z(neighbor), true));
                }
            }
        });
    }

    private void solveNetwork(Lane start, Set<Lane> solved, Map<ChipWireCell, int[]> results) {
        List<Lane> network = new ArrayList<>();
        Queue<Lane> open = new ArrayDeque<>();
        open.add(start);
        solved.add(start);
        int power = 0;
        while (!open.isEmpty()) {
            Lane lane = open.remove();
            network.add(lane);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (lane.wire().hasSeparateLanes() && side.getAxis() != lane.axis()) continue;
                ChipCell neighbor = beside(lane.wire(), side);
                if (neighbor instanceof ChipWireCell wire) {
                    Lane next = new Lane(wire, wire.hasSeparateLanes() ? side.getAxis() : Direction.Axis.Z);
                    if (solved.add(next)) open.add(next);
                } else {
                    power = Math.max(power, neighbor != null ? neighbor.signalTo(side.getOpposite()) : inputTo(lane.wire(), side));
                }
            }
        }
        for (Lane lane : network) {
            int[] result = results.computeIfAbsent(lane.wire(), ChipWireCell::getPowers);
            if (lane.wire().hasSeparateLanes()) {
                result[lane.axis() == Direction.Axis.X ? 0 : 1] = power;
            } else {
                Arrays.fill(result, power);
            }
        }
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag saved = new ListTag();
        for (ChipCell cell : cells) {
            if (cell != null) saved.add(new IntArrayTag(cell.save()));
        }
        tag.put(CELLS, saved);
        // Cell and remaining time of each tick, in order
        tag.putIntArray(TICKS, ticks.stream().sorted(TICK_ORDER)
            .flatMap(tick -> Stream.of(tick.cell().index, (int) (tick.due() - now))).mapToInt(i -> i).toArray());
        if (!held.isEmpty()) tag.putIntArray(HELD, held.keySet().stream().mapToInt(cell -> cell.index).toArray());
        return tag;
    }

    boolean load(CompoundTag tag, int[] signals) {
        ListTag saved = tag.getListOrEmpty(CELLS);
        if (saved.size() != design.size()) return false;
        System.arraycopy(signals, 0, inputs, 0, inputs.length);
        int next = 0;
        for (ChipCell cell : cells) {
            if (cell == null) continue;
            int[] data = saved.getIntArray(next++).orElse(new int[0]);
            cell.placed = true;
            cell.load(data.length < 3 ? Arrays.copyOf(data, 3) : data);
            if (cell instanceof ChipWireCell wire) changedWires.add(wire);
        }
        for (int index : tag.getIntArray(HELD).orElse(new int[0])) {
            if (index >= 0 && index < cells.length && cells[index] != null) held.put(cells[index], now - 1);
        }
        int[] savedTicks = tag.getIntArray(TICKS).orElse(new int[0]);
        for (int i = 0; i + 1 < savedTicks.length && ticks.size() < cells.length; i += 2) {
            int index = savedTicks[i];
            if (index >= 0 && index < cells.length && cells[index] != null) {
                schedule(cells[index], Math.clamp(savedTicks[i + 1], 1, MAX_WAIT));
            }
        }
        return true;
    }
}
