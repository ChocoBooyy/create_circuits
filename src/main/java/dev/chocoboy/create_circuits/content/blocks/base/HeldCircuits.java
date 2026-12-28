package dev.chocoboy.create_circuits.content.blocks.base;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Map;

public final class HeldCircuits {

    private static final Map<ServerLevel, LongSet> WAITING = new HashMap<>();

    private HeldCircuits() {}

    static void add(ServerLevel level, BlockPos pos) {
        WAITING.computeIfAbsent(level, key -> new LongLinkedOpenHashSet()).add(pos.asLong());
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && WAITING.containsKey(level)) update(level);
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level) WAITING.remove(level);
        });
    }

    private static void update(ServerLevel level) {
        WAITING.remove(level).forEach(position -> {
            BlockPos pos = BlockPos.of(position);
            if (!level.isLoaded(pos)) return;
            if (!level.shouldTickBlocksAt(pos)) {
                // Reading the block entity would keep an unloading chunk in memory
                add(level, pos);
            } else if (level.getBlockEntity(pos) instanceof SyncedBlockEntity circuit) {
                circuit.releaseIfDue(level);
            }
        });
    }
}
