package dev.chocoboy.create_circuits.content.blocks.wire;

import dev.chocoboy.create_circuits.content.blocks.base.SyncedBlockEntity;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class WireBlockEntity extends SyncedBlockEntity {

    public WireBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) WireNetworks.onLoaded(server, worldPosition);
    }

    public int getPower(Direction.Axis axis) {
        BlockState state = getBlockState();
        return state.getBlock() instanceof AbstractWireBlock wire ? wire.getPower(state, axis) : 0;
    }

    @Override
    public int getOutput() {
        return Math.max(getPower(Direction.Axis.X), getPower(Direction.Axis.Z));
    }

    @Override
    protected SignalInputs readInputs() {
        return new SignalInputs(getPower(Direction.Axis.Z), getPower(Direction.Axis.X));
    }

    @Override
    public SignalInputs getInputs() {
        return readInputs();
    }
}
