package dev.chocoboy.create_circuits.content.blocks.wire;

import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public class WireCrossingBlock extends AbstractWireBlock {

    public static final IntegerProperty NORTH_SOUTH = IntegerProperty.create("north_south", 0, 15);
    public static final IntegerProperty EAST_WEST = IntegerProperty.create("east_west", 0, 15);

    public WireCrossingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH_SOUTH, 0).setValue(EAST_WEST, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH_SOUTH, EAST_WEST);
    }

    public static IntegerProperty power(Direction.Axis axis) {
        return axis == Direction.Axis.X ? EAST_WEST : NORTH_SOUTH;
    }

    @Override
    public boolean hasSeparateLanes() {
        return true;
    }

    @Override
    public int getPower(BlockState state, Direction.Axis axis) {
        return state.getValue(power(axis));
    }

    @Override
    public BlockState withPower(BlockState state, Direction.Axis axis, int power) {
        return state.setValue(power(axis), power);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180 ? state
            : state.setValue(NORTH_SOUTH, state.getValue(EAST_WEST)).setValue(EAST_WEST, state.getValue(NORTH_SOUTH));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WireBlockEntity(CircuitsBETypes.WIRE_CROSSING.get(), pos, state);
    }
}
