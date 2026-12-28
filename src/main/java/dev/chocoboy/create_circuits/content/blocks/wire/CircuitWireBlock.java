package dev.chocoboy.create_circuits.content.blocks.wire;

import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.function.UnaryOperator;

public class CircuitWireBlock extends AbstractWireBlock {

    public static final IntegerProperty POWER = BlockStateProperties.POWER;

    public CircuitWireBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(POWER, 0);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(connection(side), false);
        }
        registerDefaultState(state);
    }

    public static BooleanProperty connection(Direction side) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(side);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST, POWER);
    }

    @Override
    public boolean hasSeparateLanes() {
        return false;
    }

    @Override
    public int getPower(BlockState state, Direction.Axis axis) {
        return state.getValue(POWER);
    }

    @Override
    public BlockState withPower(BlockState state, Direction.Axis axis, int power) {
        return state.setValue(POWER, power);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = context.getClickedPos().relative(side);
            state = state.setValue(connection(side), connects(context.getLevel(), neighbor, context.getLevel().getBlockState(neighbor), side));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return side.getAxis().isHorizontal()
            ? state.setValue(connection(side), connects(level, neighborPos, neighbor, side)) : state;
    }

    private static boolean connects(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        return state.shouldRedstoneWireConnectTo(level, pos, side);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return moveConnections(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return moveConnections(state, mirror::mirror);
    }

    private static BlockState moveConnections(BlockState state, UnaryOperator<Direction> moved) {
        BlockState result = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            result = result.setValue(connection(moved.apply(side)), state.getValue(connection(side)));
        }
        return result;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WireBlockEntity(CircuitsBETypes.CIRCUIT_WIRE.get(), pos, state);
    }
}
