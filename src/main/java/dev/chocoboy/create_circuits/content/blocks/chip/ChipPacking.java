package dev.chocoboy.create_circuits.content.blocks.chip;

import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBlock;
import dev.chocoboy.create_circuits.signal.SignalReaders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/** Wires go both ways, so what they touch outside the selection decides what a side is for. */
public final class ChipPacking {

    private static final Set<Property<?>> REACTIONS = Set.of(BlockStateProperties.POWERED, BlockStateProperties.LIT,
        BlockStateProperties.EXTENDED, BlockStateProperties.TRIGGERED, BlockStateProperties.OPEN, BlockStateProperties.ENABLED);

    private enum Outside { NOTHING, GIVES, TAKES, WIRE }

    private static final class Network {
        boolean driven;
        boolean read;
        boolean drivenFromOutside;
    }

    private record Crossing(Object source, int cell, Direction side, Outside outside) {}

    private static final class PackingException extends Exception {

        final transient Component reason;

        PackingException(String key, Object... args) {
            super(key, null, false, false);
            this.reason = ChipItem.text("error." + key, args);
        }
    }

    public record Result(ChipDesign design, Component error) {}

    private final Level level;
    private final BlockPos origin;
    private final int width;
    private final int depth;
    private final Direction facing;
    private final BlockState[] states;
    private final Map<Integer, Network> networks = new HashMap<>();

    private ChipPacking(Level level, BlockPos origin, int width, int depth, Direction facing) {
        this.level = level;
        this.origin = origin;
        this.width = width;
        this.depth = depth;
        this.facing = facing;
        this.states = new BlockState[width * depth];
    }

    public static boolean fits(BlockPos first, BlockPos second) {
        return first.getY() == second.getY() && Math.abs(first.getX() - second.getX()) < ChipDesign.MAX_SIZE
            && Math.abs(first.getZ() - second.getZ()) < ChipDesign.MAX_SIZE;
    }

    public static Result pack(Level level, BlockPos first, BlockPos second, Direction facing) {
        BlockPos origin = BlockPos.min(first, second);
        int width = Math.abs(first.getX() - second.getX()) + 1;
        int depth = Math.abs(first.getZ() - second.getZ()) + 1;
        try {
            return new Result(new ChipPacking(level, origin, width, depth, facing).pack(), null);
        } catch (PackingException problem) {
            return new Result(null, problem.reason);
        }
    }

    private ChipDesign pack() throws PackingException {
        List<Block> palette = new ArrayList<>();
        Integer[] cells = new Integer[states.length];
        Arrays.fill(cells, 0);
        for (int i = 0; i < states.length; i++) {
            BlockState state = level.getBlockState(pos(i));
            if (state.isAir()) continue;
            Block block = state.getBlock();
            if (!ChipParts.canPack(block)) throw new PackingException("cannot_pack", block.getName());
            states[i] = state;
            if (!palette.contains(block)) palette.add(block);
            cells[i] = ChipDesign.cell(palette.indexOf(block), facingOf(state), ChipParts.readSetting(level.getBlockEntity(pos(i))));
        }
        if (palette.isEmpty()) throw new PackingException("empty");

        findNetworks();
        return new ChipDesign(width, facing, palette, List.of(cells), findPorts());
    }

    private BlockPos pos(int cell) {
        return origin.offset(cell % width, 0, cell / width);
    }

    private static Direction facingOf(BlockState state) {
        return state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
    }

    private int beside(int cell, Direction side) {
        int x = cell % width + side.getStepX();
        int z = cell / width + side.getStepZ();
        return x < 0 || z < 0 || x >= width || z >= depth ? -1 : z * width + x;
    }

    private static int lane(int cell, Block wire, Direction side) {
        return cell * 2 + (ChipParts.hasSeparateLanes(wire) && side.getAxis() == Direction.Axis.X ? 1 : 0);
    }

    private void findNetworks() {
        for (int i = 0; i < states.length; i++) {
            if (states[i] == null || !ChipParts.isWire(states[i].getBlock())) continue;
            findNetwork(i, Direction.NORTH);
            findNetwork(i, Direction.EAST);
        }
    }

    private void findNetwork(int start, Direction along) {
        int first = lane(start, states[start].getBlock(), along);
        if (networks.containsKey(first)) return;
        Network network = new Network();
        networks.put(first, network);
        Queue<Integer> open = new ArrayDeque<>(List.of(first));
        while (!open.isEmpty()) {
            int lane = open.remove();
            int cell = lane / 2;
            Block wire = states[cell].getBlock();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (lane(cell, wire, side) != lane) continue;
                int next = beside(cell, side);
                if (next < 0 || states[next] == null) continue;
                Block block = states[next].getBlock();
                if (ChipParts.isWire(block)) {
                    int nextLane = lane(next, block, side);
                    if (networks.putIfAbsent(nextLane, network) == null) open.add(nextLane);
                } else {
                    Direction blockFacing = facingOf(states[next]);
                    network.driven |= ChipParts.hasOutput(block, blockFacing, side.getOpposite());
                    network.read |= ChipParts.hasInput(block, blockFacing, side.getOpposite());
                }
            }
        }
    }

    private List<Integer> findPorts() throws PackingException {
        List<Crossing> crossings = new ArrayList<>();
        for (int cell = 0; cell < states.length; cell++) {
            if (states[cell] == null) continue;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (beside(cell, side) < 0) addCrossing(crossings, cell, side);
            }
        }
        Integer[] ports = {0, 0, 0, 0};
        Crossing[] used = new Crossing[4];
        for (Crossing crossing : crossings) {
            int i = crossing.side().get2DDataValue();
            int port = ChipDesign.port(crossing.cell(), isOutput(crossing));
            if (used[i] != null && (used[i].source() != crossing.source() || (ports[i] & 1) != (port & 1))) {
                throw new PackingException("conflict", ChipBlock.sideName(crossing.side(), facing));
            }
            if (used[i] != null) continue;
            used[i] = crossing;
            ports[i] = port;
        }
        if (crossings.isEmpty()) throw new PackingException("no_connections");
        return List.of(ports);
    }

    private void addCrossing(List<Crossing> crossings, int cell, Direction side) {
        Block block = states[cell].getBlock();
        BlockPos neighbor = pos(cell).relative(side);
        Outside outside = lookOutside(neighbor, side);
        if (ChipParts.isWire(block)) {
            if (outside == Outside.NOTHING) return;
            Network network = networks.get(lane(cell, block, side));
            network.drivenFromOutside |= outside == Outside.GIVES;
            crossings.add(new Crossing(network, cell, side, outside));
        } else if (ChipParts.hasOutput(block, facingOf(states[cell]), side)) {
            crossings.add(new Crossing(cell, cell, side, Outside.TAKES));
        } else if (!(block instanceof NumberDisplayBlock) && ChipParts.hasInput(block, facingOf(states[cell]), side)
                && (outside == Outside.GIVES || outside == Outside.WIRE || level.getBlockState(neighbor).hasAnalogOutputSignal())) {
            crossings.add(new Crossing(cell, cell, side, Outside.GIVES));
        }
    }

    private boolean isOutput(Crossing crossing) throws PackingException {
        if (crossing.outside() != Outside.WIRE) return crossing.outside() == Outside.TAKES;
        Network network = (Network) crossing.source();
        if (network.driven || network.drivenFromOutside) return true;
        if (network.read) return false;
        throw new PackingException("unclear", ChipBlock.sideName(crossing.side(), facing));
    }

    private Outside lookOutside(BlockPos pos, Direction side) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        Direction back = side.getOpposite();
        if (ChipParts.isWire(block) || state.is(Blocks.REDSTONE_WIRE)) return Outside.WIRE;
        if (block instanceof ChipBlock) {
            ChipSide used = ChipBlock.getSide(state, back);
            return used.isOutput() ? Outside.GIVES : used.isInput() ? Outside.TAKES : Outside.NOTHING;
        }
        if (ChipParts.canPack(block)) {
            if (ChipParts.hasOutput(block, facingOf(state), back)) return Outside.GIVES;
            return ChipParts.hasInput(block, facingOf(state), back) ? Outside.TAKES : Outside.NOTHING;
        }
        if (block instanceof DiodeBlock) {
            Direction diodeFacing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            if (diodeFacing == side) return Outside.GIVES;
            return diodeFacing == back || block instanceof ComparatorBlock ? Outside.TAKES : Outside.NOTHING;
        }
        if (block instanceof ObserverBlock) return state.getValue(BlockStateProperties.FACING) == side ? Outside.GIVES : Outside.NOTHING;
        if (state.isSignalSource() || level.getSignal(pos, side) > 0 || SignalReaders.readExtraSources(level, pos) > 0) return Outside.GIVES;
        if (state.shouldRedstoneWireConnectTo(level, pos, side) || state.getProperties().stream().anyMatch(REACTIONS::contains)) return Outside.TAKES;
        return Outside.NOTHING;
    }
}
