package dev.chocoboy.create_circuits.content.blocks.base;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface CircuitBlock {

    void refresh(BlockState state, Level level, BlockPos pos);

    default void react(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SyncedBlockEntity circuit && circuit.mustWait()) return;
        refresh(state, level, pos);
    }
}
