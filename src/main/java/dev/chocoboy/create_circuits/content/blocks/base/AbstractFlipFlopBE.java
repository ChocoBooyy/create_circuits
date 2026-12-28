package dev.chocoboy.create_circuits.content.blocks.base;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
            if (level != null && !level.isClientSide()) {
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
    protected void saveAdditional(ValueOutput data) {
        data.putInt("Output", output);
        super.saveAdditional(data);
    }

    @Override
    protected void loadAdditional(ValueInput data) {
        output = data.getIntOr("Output", 0);
        super.loadAdditional(data);
    }
}
