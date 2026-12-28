package dev.chocoboy.create_circuits.content.blocks.base;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public interface CircuitBlock {

    void refresh(BlockState state, Level level, BlockPos pos);

    default void react(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SyncedBlockEntity circuit && circuit.mustWait()) return;
        refresh(state, level, pos);
    }

    /** The output also goes through a solid block, so update behind it too. */
    static void updateBehindOutput(Level level, BlockPos pos, BlockState state) {
        BlockPos output = pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite());
        if (level.getBlockState(output).isRedstoneConductor(level, output)) level.updateNeighborsAt(output, state.getBlock());
    }

    static void updateBehindTurned(Level level, BlockPos pos, BlockState oldState, BlockState state) {
        if (!oldState.is(state.getBlock())
            || oldState.getValue(BlockStateProperties.HORIZONTAL_FACING) == state.getValue(BlockStateProperties.HORIZONTAL_FACING)) return;
        updateBehindOutput(level, pos, oldState);
        updateBehindOutput(level, pos, state);
    }
}
