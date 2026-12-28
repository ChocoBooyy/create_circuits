package dev.chocoboy.create_circuits.content.blocks.comparison.comparator;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SignalComparatorBlock extends AbstractDeviceBlock {

    public SignalComparatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SignalComparatorBE(CircuitsBETypes.SIGNAL_COMPARATOR.get(), pos, state);
    }
}
