package dev.chocoboy.create_circuits.content.blocks.memory.counter;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractEdgeTriggeredBE;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CounterBE extends AbstractEdgeTriggeredBE {

    private static final int VALUES = 16;

    public CounterBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean isTwoInput() {
        return true;
    }

    @Override
    protected void onInputs(SignalInputs inputs, boolean triggered) {
        if (inputs.b() > 0) {
            setOutput(0);
        } else if (triggered) {
            setOutput((output + 1) % VALUES);
        }
    }
}
