package dev.chocoboy.create_circuits.content.blocks.base;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import dev.chocoboy.create_circuits.signal.SignalReaders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public abstract class AbstractSignalBE extends SyncedBlockEntity {

    private int output;

    protected AbstractSignalBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int compute(int a, int b) {
        return ((AbstractSignalBlock) getBlockState().getBlock()).compute(a, b);
    }

    protected boolean isTwoInput() {
        return true;
    }

    public void updateOutput() {
        if (level == null || level.isClientSide) return;
        BlockPos pos = worldPosition;

        SignalInputs inputs = readInputs();
        boolean inputsChanged = rememberInputs(inputs);
        int next = Math.min(15, Math.max(0, compute(inputs.a(), inputs.b())));
        if (next != output) {
            // Showing the inputs can already have changed the output this tick
            if (mustWait()) return;
            output = next;
            countChange();
            setChanged();
            BlockState state = getBlockState();
            // Notify neighbors and comparators, and ensure clients are updated
            level.updateNeighborsAt(pos, state.getBlock());
            CircuitBlock.updateBehindOutput(level, pos, state);
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
            level.sendBlockUpdated(pos, state, state, 3);
        } else if (inputsChanged && CreateCircuits.isCreateLoaded()) {
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    protected SignalInputs readInputs() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return SignalReaders.readInputs(level, worldPosition, facing, isTwoInput());
    }

    @Override
    public int getOutput() {
        return output;
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        compound.putInt("Output", output);
        super.saveAdditional(compound, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        boolean wasOn = output > 0;
        output = compound.getInt("Output");
        if (level != null && level.isClientSide && wasOn != output > 0) {
            // The look can change without a new block state
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        super.loadAdditional(compound, registries);
    }
}
