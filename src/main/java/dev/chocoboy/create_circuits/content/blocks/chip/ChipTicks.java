package dev.chocoboy.create_circuits.content.blocks.chip;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Must run right after the wires in the world. */
public final class ChipTicks {

    private static final Map<ServerLevel, LongSet> WAITING = new HashMap<>();

    private ChipTicks() {}

    static void add(ServerLevel level, BlockPos pos) {
        WAITING.computeIfAbsent(level, key -> new LongLinkedOpenHashSet()).add(pos.asLong());
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && WAITING.containsKey(level)) {
                chips(level, WAITING.get(level)).forEach(ChipBE::passOnChangedWires);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LevelTickEvent.Post event) -> {
            if (!(event.getLevel() instanceof ServerLevel level)) return;
            LongSet waiting = WAITING.remove(level);
            if (waiting == null) return;
            List<ChipBE> chips = chips(level, waiting);
            chips.forEach(ChipBE::takeReadyWires);
            chips.forEach(ChipBE::solveWires);
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level) WAITING.remove(level);
        });
    }

    private static List<ChipBE> chips(ServerLevel level, LongSet positions) {
        List<ChipBE> chips = new ArrayList<>();
        positions.forEach(position -> {
            BlockPos pos = BlockPos.of(position);
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ChipBE chip) chips.add(chip);
        });
        return chips;
    }
}
