package dev.chocoboy.create_circuits.content.blocks.arithmetic.divider;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DividerBlock extends AbstractDeviceBlock {

    public DividerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean isTwoInput() {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DividerBE(CircuitsBETypes.DIVIDER.get(), pos, state);
    }
}
