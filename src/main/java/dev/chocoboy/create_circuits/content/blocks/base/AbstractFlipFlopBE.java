package dev.chocoboy.create_circuits.content.blocks.base;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class AbstractFlipFlopBE extends SyncedBlockEntity {

    protected int output;

    protected AbstractFlipFlopBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int getOutput() {
        return output;
    }

    protected void setOutput(int value) {
        int next = Math.min(15, Math.max(0, value));
        if (next != output) {
            output = next;
            setChanged();
            if (level != null && !level.isClientSide) {
                BlockState state = getBlockState();
                level.updateNeighborsAt(worldPosition, state.getBlock());
                CircuitBlock.updateBehindOutput(level, worldPosition, state);
                level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
                level.sendBlockUpdated(worldPosition, state, state, 3);
            }
        }
    }

    public abstract void onNeighborChanged();

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        compound.putInt("Output", output);
        super.saveAdditional(compound, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        output = compound.getInt("Output");
        super.loadAdditional(compound, registries);
    }
}
