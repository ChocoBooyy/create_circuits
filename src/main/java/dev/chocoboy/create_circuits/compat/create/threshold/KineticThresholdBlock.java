package dev.chocoboy.create_circuits.compat.create.threshold;

import com.simibubi.create.foundation.block.IBE;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.tools.WrenchableCircuit;
import dev.chocoboy.create_circuits.content.blocks.base.CircuitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class KineticThresholdBlock extends Block
        implements IBE<KineticThresholdBlockEntity>, WrenchableCircuit, CircuitBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    public KineticThresholdBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void refresh(BlockState state, Level level, BlockPos pos) {
        KineticThresholdBlockEntity be = getBlockEntity(level, pos);
        if (be == null) return;
        boolean powered = be.measure(state.getValue(FACING));
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            updateOutputSide(state, level, pos);
        }
    }

    private void updateOutputSide(BlockState state, Level level, BlockPos pos) {
        level.updateNeighborsAt(pos, this);
        level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), this);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (!level.isClientSide) {
            refresh(state, level, pos);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        if (level.isClientSide) return;
        boolean turned = oldState.is(this) && oldState.getValue(FACING) != state.getValue(FACING);
        if (turned && oldState.getValue(POWERED)) {
            updateOutputSide(oldState, level, pos);
        }
        if (turned || !oldState.is(this)) {
            refresh(state, level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        IBE.onRemove(state, level, pos, newState);
        if (!level.isClientSide && !newState.is(this) && state.getValue(POWERED)) {
            updateOutputSide(state, level, pos);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) && direction == state.getValue(FACING) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction == state.getValue(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Class<KineticThresholdBlockEntity> getBlockEntityClass() {
        return KineticThresholdBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends KineticThresholdBlockEntity> getBlockEntityType() {
        return CreateCircuitsBlocks.KINETIC_THRESHOLD_BE.get();
    }
}
