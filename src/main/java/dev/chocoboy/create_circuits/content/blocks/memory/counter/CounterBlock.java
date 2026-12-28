package dev.chocoboy.create_circuits.content.blocks.memory.counter;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CounterBlock extends AbstractDeviceBlock {

    public CounterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean isTwoInput() {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CounterBE(CircuitsBETypes.COUNTER.get(), pos, state);
    }
}
