package dev.chocoboy.create_circuits.content.blocks.values.randomizer;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractEdgeTriggeredBE;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class RandomizerBE extends AbstractEdgeTriggeredBE {

    private static final int VALUES = 16;

    public RandomizerBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void onInputs(SignalInputs inputs, boolean triggered) {
        if (triggered) setOutput(level.getRandom().nextInt(VALUES));
    }
}
