package dev.chocoboy.create_circuits.content.blocks.memory.cell;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractEdgeTriggeredBE;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class MemoryCellBE extends AbstractEdgeTriggeredBE {

    public MemoryCellBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean isTwoInput() {
        return true;
    }

    @Override
    protected int getTrigger(SignalInputs inputs) {
        return inputs.b();
    }

    @Override
    protected void onInputs(SignalInputs inputs, boolean triggered) {
        if (triggered) setOutput(inputs.a());
    }
}
