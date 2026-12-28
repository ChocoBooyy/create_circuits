package dev.chocoboy.create_circuits.content.blocks.wire;

import dev.chocoboy.create_circuits.signal.SignalReaders;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/** Dust beside a wire is powered by it, so only real sources count. Never reads unloaded chunks. */
final class WireSolver {

    static final int MAX_SIZE = 1024;

    private static final int MAX_POWER = 15;

    record Lane(BlockPos pos, Direction.Axis axis) {}

    private static class Point {
        int value;
        final List<Point> equal = new ArrayList<>();
        final List<Point> weaker = new ArrayList<>();

        void raise(int signal) {
            value = Math.max(value, signal);
        }
    }

    static final class Network extends Point {
        private final List<Lane> lanes = new ArrayList<>();
        private boolean tooLarge;
        private BlockPos feeder;

        List<Lane> lanes() {
            return lanes;
        }

        BlockPos feeder() {
            return value() > 0 ? feeder : null;
        }

        int value() {
            return tooLarge ? 0 : value;
        }
    }

    private static final class Dust extends Point {
        final BlockPos pos;
        int distance = Integer.MAX_VALUE;
        List<Dust> inputs;

        Dust(BlockPos pos) {
            this.pos = pos;
        }
    }

    private final ServerLevel level;
    private final Map<Lane, Network> networkOf = new HashMap<>();
    private final Set<Network> networks = new LinkedHashSet<>();
    private final Map<BlockPos, Dust> dusts = new HashMap<>();
    private final Queue<Dust> openDust = new ArrayDeque<>();
    private final LongSet missingChunks = new LongLinkedOpenHashSet();

    WireSolver(ServerLevel level) {
        this.level = level;
    }

    Network solve(Lane start) {
        Network network = networkAt(start);
        while (!openDust.isEmpty()) {
            expand(openDust.remove());
        }
        spread();
        return network;
    }

    Collection<Network> networks() {
        return networks;
    }

    LongSet missingChunks() {
        return missingChunks;
    }

    private boolean isLoaded(BlockPos pos) {
        if (level.isLoaded(pos)) return true;
        if (!level.isOutsideBuildHeight(pos)) missingChunks.add(ChunkPos.asLong(pos));
        return false;
    }

    private static Lane lane(AbstractWireBlock wire, BlockPos pos, Direction side) {
        return new Lane(pos, wire.hasSeparateLanes() ? side.getAxis() : Direction.Axis.Z);
    }

    private Network networkAt(Lane start) {
        Network known = networkOf.get(start);
        if (known != null) return known;

        Network network = new Network();
        networks.add(network);
        networkOf.put(start, network);
        Queue<Lane> open = new ArrayDeque<>();
        open.add(start);
        while (!open.isEmpty()) {
            Lane lane = open.remove();
            network.lanes.add(lane);
            if (network.lanes.size() > MAX_SIZE) network.tooLarge = true;
            boolean oneAxis = ((AbstractWireBlock) level.getBlockState(lane.pos()).getBlock()).hasSeparateLanes();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (oneAxis && side.getAxis() != lane.axis()) continue;
                BlockPos pos = lane.pos().relative(side);
                if (!isLoaded(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof AbstractWireBlock wire) {
                    Lane next = lane(wire, pos, side);
                    Network other = networkOf.get(next);
                    if (other == null) {
                        // Past the limit, only switch off what is still on
                        if (network.tooLarge && wire.getPower(state, side.getAxis()) == 0) continue;
                        networkOf.put(next, network);
                        open.add(next);
                    } else if (other != network) {
                        network.tooLarge = true;
                    }
                } else if (!network.tooLarge) {
                    network.raise(signalFrom(pos, state, side, network));
                    network.raise(SignalReaders.readExtraSources(level, pos));
                }
            }
        }
        return network;
    }

    /** Like Level.getSignal, but ignores dust and wires. */
    private int signalFrom(BlockPos pos, BlockState state, Direction side, Network network) {
        if (state.is(Blocks.REDSTONE_WIRE)) {
            connectDust(pos, state, side, network);
            return 0;
        }
        int signal = state.getSignal(level, pos, side);
        if (!state.shouldCheckWeakPower(level, pos, side)) return signal;
        for (Direction behind : Direction.values()) {
            BlockPos sourcePos = pos.relative(behind);
            if (!isLoaded(sourcePos)) continue;
            BlockState source = level.getBlockState(sourcePos);
            if (source.is(Blocks.REDSTONE_WIRE)) {
                connectDust(sourcePos, source, behind, network);
            } else if (!(source.getBlock() instanceof AbstractWireBlock)) {
                signal = Math.max(signal, source.getDirectSignal(level, sourcePos, behind));
            }
        }
        return signal;
    }

    private void connectDust(BlockPos pos, BlockState state, Direction side, Network network) {
        if (network == null || side == Direction.DOWN) return;
        if (side != Direction.UP
                && !state.getValue(RedStoneWireBlock.PROPERTY_BY_DIRECTION.get(side.getOpposite())).isConnected()) return;
        reach(dustAt(pos), 1).equal.add(network);
    }

    private Dust dustAt(BlockPos pos) {
        return dusts.computeIfAbsent(pos, Dust::new);
    }

    private Dust reach(Dust dust, int distance) {
        if (distance < dust.distance && distance <= MAX_POWER) {
            dust.distance = distance;
            openDust.add(dust);
        }
        return dust;
    }

    private void expand(Dust dust) {
        if (dust.inputs == null) {
            dust.inputs = new ArrayList<>();
            readSources(dust);
            readDust(dust);
        }
        for (Dust input : dust.inputs) {
            reach(input, dust.distance + 1);
        }
    }

    private void readSources(Dust dust) {
        for (Direction side : Direction.values()) {
            BlockPos pos = dust.pos.relative(side);
            if (!isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof AbstractWireBlock wire) {
                if (side.getAxis().isHorizontal()) networkAt(lane(wire, pos, side)).equal.add(dust);
            } else if (!state.is(Blocks.REDSTONE_WIRE)) {
                dust.raise(signalFrom(pos, state, side, null));
            }
        }
    }

    private void readDust(Dust dust) {
        BlockPos above = dust.pos.above();
        boolean covered = level.getBlockState(above).isRedstoneConductor(level, above);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = dust.pos.relative(side);
            if (!isLoaded(pos)) continue;
            addInput(dust, pos);
            if (!level.getBlockState(pos).isRedstoneConductor(level, pos)) {
                addInput(dust, pos.below());
            } else if (!covered) {
                addInput(dust, pos.above());
            }
        }
    }

    private void addInput(Dust dust, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.REDSTONE_WIRE)) return;
        Dust input = dustAt(pos);
        input.weaker.add(dust);
        dust.inputs.add(input);
    }

    /** Strongest first, so each point is final when reached. */
    private void spread() {
        List<List<Point>> byStrength = new ArrayList<>();
        for (int strength = 0; strength <= MAX_POWER; strength++) {
            byStrength.add(new ArrayList<>());
        }
        networks.forEach(network -> {
            network.value = Math.min(network.value(), MAX_POWER);
            byStrength.get(network.value).add(network);
        });
        dusts.values().forEach(dust -> {
            dust.value = Math.min(dust.value, MAX_POWER);
            byStrength.get(dust.value).add(dust);
        });
        for (int strength = MAX_POWER; strength > 0; strength--) {
            List<Point> points = byStrength.get(strength);
            // Grows while it is read
            for (int i = 0; i < points.size(); i++) {
                Point point = points.get(i);
                if (point.value != strength) continue;
                for (Point next : point.equal) {
                    if (pass(next, strength, byStrength) && next instanceof Network network && point instanceof Dust dust) {
                        network.feeder = dust.pos;
                    }
                }
                for (Point next : point.weaker) pass(next, strength - 1, byStrength);
            }
        }
    }

    private static boolean pass(Point point, int strength, List<List<Point>> byStrength) {
        if (point.value >= strength || point instanceof Network network && network.tooLarge) return false;
        point.value = strength;
        byStrength.get(strength).add(point);
        return true;
    }
}
