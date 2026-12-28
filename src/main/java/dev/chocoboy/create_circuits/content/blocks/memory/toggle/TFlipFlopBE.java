package dev.chocoboy.create_circuits.content.blocks.memory.toggle;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractEdgeTriggeredBE;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TFlipFlopBE extends AbstractEdgeTriggeredBE {

    public TFlipFlopBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void onInputs(SignalInputs inputs, boolean triggered) {
        if (triggered) setOutput(output > 0 ? 0 : 15);
    }
}
