package dev.chocoboy.create_circuits.content.blocks.wire;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Networks are calculated once at the end of the tick, so loops don't recurse. */
public final class WireNetworks {

    private static final Map<ServerLevel, WireNetworks> LEVELS = new HashMap<>();

    private final ServerLevel level;
    private LongSet changed = new LongLinkedOpenHashSet();
    private LongSet loaded = new LongLinkedOpenHashSet();
    private final Long2ObjectMap<LongSet> waiting = new Long2ObjectOpenHashMap<>();

    private static final class Result {
        private final BlockPos pos;
        private final BlockState oldState;
        private final WireBlockEntity wire;
        private BlockState state;
        private int muted;

        Result(ServerLevel level, BlockPos pos) {
            this.pos = pos;
            this.oldState = level.getBlockState(pos);
            this.wire = (WireBlockEntity) level.getBlockEntity(pos);
            this.state = oldState;
            this.muted = wire.getMuted();
        }

        void set(WireSolver.Lane lane, int power, BlockPos feeder) {
            AbstractWireBlock block = (AbstractWireBlock) state.getBlock();
            state = block.withPower(state, lane.axis(), power);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (block.hasSeparateLanes() && side.getAxis() != lane.axis()) continue;
                int bit = WireBlockEntity.bit(side);
                muted = pos.relative(side).equals(feeder) ? muted | bit : muted & ~bit;
            }
        }

        boolean isChange() {
            return state != oldState || muted != wire.getMuted();
        }
    }

    private WireNetworks(ServerLevel level) {
        this.level = level;
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) update(level);
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel level && LEVELS.containsKey(level)) {
                WireNetworks networks = LEVELS.get(level);
                LongSet wires = networks.waiting.remove(event.getChunk().getPos().toLong());
                if (wires != null) networks.loaded.addAll(wires);
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level) LEVELS.remove(level);
        });
    }

    private static WireNetworks of(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, WireNetworks::new);
    }

    static void onChanged(ServerLevel level, BlockPos pos) {
        of(level).changed.add(pos.asLong());
    }

    static void onLoaded(ServerLevel level, BlockPos pos) {
        of(level).loaded.add(pos.asLong());
    }

    public static void update(ServerLevel level) {
        WireNetworks networks = LEVELS.get(level);
        if (networks != null) networks.update();
    }

    private void update() {
        if (changed.isEmpty() && loaded.isEmpty()) return;
        // This can change the surroundings again, handled next tick
        LongSet changedNow = changed;
        LongSet loadedNow = loaded;
        changed = new LongLinkedOpenHashSet();
        loaded = new LongLinkedOpenHashSet();

        Set<WireSolver.Lane> solved = new HashSet<>();
        Map<BlockPos, Result> results = new LinkedHashMap<>();
        changedNow.forEach(pos -> solve(BlockPos.of(pos), false, solved, results));
        loadedNow.forEach(pos -> solve(BlockPos.of(pos), true, solved, results));
        apply(results);
    }

    private void solve(BlockPos pos, boolean justLoaded, Set<WireSolver.Lane> solved, Map<BlockPos, Result> results) {
        if (!level.isLoaded(pos) || !(level.getBlockState(pos).getBlock() instanceof AbstractWireBlock wire)) return;
        for (Direction.Axis axis : wire.hasSeparateLanes()
                ? new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z} : new Direction.Axis[] {Direction.Axis.Z}) {
            WireSolver.Lane start = new WireSolver.Lane(pos, axis);
            if (solved.contains(start)) continue;
            WireSolver solver = new WireSolver(level);
            WireSolver.Network network = solver.solve(start);
            if (justLoaded && !solver.missingChunks().isEmpty()) {
                // The source may be in the unloaded part, so keep the saved signal
                solved.addAll(network.lanes());
                waiting.computeIfAbsent(solver.missingChunks().iterator().nextLong(), chunk -> new LongOpenHashSet()).add(pos.asLong());
                continue;
            }
            for (WireSolver.Network result : solver.networks()) {
                for (WireSolver.Lane lane : result.lanes()) {
                    solved.add(lane);
                    results.computeIfAbsent(lane.pos(), wirePos -> new Result(level, wirePos))
                        .set(lane, result.value(), result.feeder());
                }
            }
        }
    }

    /** Change all wires before updating the blocks beside them. */
    private void apply(Map<BlockPos, Result> results) {
        results.entrySet().removeIf(entry -> !entry.getValue().isChange());
        results.forEach((pos, result) -> {
            if (result.wire.getMuted() != result.muted) result.wire.setMuted(result.muted);
            if (level.getBlockState(pos) != result.state) level.setBlock(pos, result.state, Block.UPDATE_CLIENTS);
        });
        LongSet told = new LongOpenHashSet();
        results.forEach((pos, result) -> {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = pos.relative(side);
                if (level.isLoaded(neighbor) && !(level.getBlockState(neighbor).getBlock() instanceof AbstractWireBlock)
                        && told.add(neighbor.asLong())) {
                    level.neighborChanged(neighbor, result.state.getBlock(), pos);
                }
            }
        });
    }
}
