package dev.chocoboy.create_circuits.content.blocks.wire;

import dev.chocoboy.create_circuits.content.blocks.base.CircuitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractWireBlock extends Block implements EntityBlock, CircuitBlock {

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    protected AbstractWireBlock(Properties properties) {
        super(properties);
    }

    public abstract boolean hasSeparateLanes();

    public abstract int getPower(BlockState state, Direction.Axis axis);

    public abstract BlockState withPower(BlockState state, Direction.Axis axis, int power);

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** Never power through blocks, or the signal comes back. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (!direction.getAxis().isHorizontal()) return 0;
        int power = getPower(state, direction.getAxis());
        if (power > 0 && level.getBlockEntity(pos) instanceof WireBlockEntity wire && wire.isMuted(direction.getOpposite())) return 0;
        return power;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && direction.getAxis().isHorizontal();
    }

    @Override
    public void refresh(BlockState state, Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) WireNetworks.onChanged(server, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        refresh(state, level, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        if (!oldState.is(this)) refresh(state, level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        super.onRemove(state, level, pos, newState, moving);
        if (newState.is(this) || !(level instanceof ServerLevel server)) return;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            WireNetworks.onChanged(server, pos.relative(side));
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
