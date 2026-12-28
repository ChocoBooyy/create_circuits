package dev.chocoboy.create_circuits.compat.create.tools;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import dev.chocoboy.create_circuits.content.blocks.base.CircuitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public interface WrenchableCircuit extends IWrenchable {

    @Override
    default BlockState getRotatedBlockState(BlockState state, Direction clickedFace) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing.getClockWise());
    }

    @Override
    default InteractionResult onWrenched(BlockState state, UseOnContext context) {
        InteractionResult result = IWrenchable.super.onWrenched(state, context);
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState rotated = level.getBlockState(pos);
        // The block entity only knows the new direction after the block was replaced
        if (!level.isClientSide && rotated.getBlock() instanceof CircuitBlock circuit) {
            circuit.refresh(rotated, level, pos);
        }
        return result;
    }
}
