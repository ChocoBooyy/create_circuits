package dev.chocoboy.create_circuits.compat.create;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.chocoboy.create_circuits.content.blocks.base.CircuitBlock;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Map;

/** Create changes speed and stress without a block update. */
public final class MachineWatcher {

    private static final Map<ServerLevel, Pending> PENDING = new HashMap<>();

    private MachineWatcher() {}

    private record Pending(LongSet machines, LongSet circuits) {
        Pending() {
            this(new LongOpenHashSet(), new LongOpenHashSet());
        }
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(MachineWatcher::onLevelTick);
        NeoForge.EVENT_BUS.addListener(MachineWatcher::onLevelUnload);
    }

    public static void onMachineChanged(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            pending(server).machines().add(pos.asLong());
        }
    }

    public static void onCircuitLoaded(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            pending(server).circuits().add(pos.asLong());
        }
    }

    private static Pending pending(ServerLevel level) {
        return PENDING.computeIfAbsent(level, key -> new Pending());
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        // Refreshing can change machines again, handle those next tick
        Pending pending = PENDING.remove(level);
        if (pending == null) return;

        LongSet circuits = pending.circuits();
        pending.machines().forEach(machine -> {
            BlockPos pos = BlockPos.of(machine);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                circuits.add(pos.relative(side).asLong());
            }
        });
        circuits.forEach(circuit -> refresh(level, BlockPos.of(circuit)));
    }

    private static void refresh(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CircuitBlock circuit)) return;

        boolean allLoaded = true;
        boolean hasMachine = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = pos.relative(side);
            if (!level.isLoaded(neighbor)) {
                allLoaded = false;
            } else if (level.getBlockEntity(neighbor) instanceof KineticBlockEntity) {
                hasMachine = true;
            }
        }
        if (!hasMachine) return;
        if (allLoaded) {
            circuit.refresh(state, level, pos);
        } else {
            // Don't load the missing chunk
            onCircuitLoaded(level, pos);
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PENDING.remove(level);
        }
    }
}
