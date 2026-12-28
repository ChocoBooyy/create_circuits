package dev.chocoboy.create_circuits.compat.create.clutch;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

public class LogicClutchBlock extends HorizontalAxisKineticBlock implements IBE<LogicClutchBlockEntity> {

    public static final BooleanProperty ENGAGED = BooleanProperty.create("engaged");

    public LogicClutchBlock(Properties properties) {
        // Not a conductor, or signals pass from one input side to the other
        super(properties.isRedstoneConductor((state, level, pos) -> false));
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_AXIS, Direction.Axis.X).setValue(ENGAGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(ENGAGED));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        updateInputs(level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (oldState.is(this) && oldState.getValue(HORIZONTAL_AXIS) != state.getValue(HORIZONTAL_AXIS)) {
            updateInputs(level, pos);
        }
    }

    private void updateInputs(Level level, BlockPos pos) {
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, LogicClutchBlockEntity::onInputsChanged);
        }
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && direction.getAxis().isHorizontal() && direction.getAxis() != state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction clickedFace) {
        return super.getRotatedBlockState(state, Direction.UP);
    }

    @Override
    public Class<LogicClutchBlockEntity> getBlockEntityClass() {
        return LogicClutchBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends LogicClutchBlockEntity> getBlockEntityType() {
        return CreateCircuitsBlocks.LOGIC_CLUTCH_BE.get();
    }
}
