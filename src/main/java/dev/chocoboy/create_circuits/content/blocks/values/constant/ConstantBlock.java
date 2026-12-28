package dev.chocoboy.create_circuits.content.blocks.values.constant;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ConstantBlock extends AbstractDeviceBlock {

    public ConstantBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConstantBE(CircuitsBETypes.CONSTANT.get(), pos, state);
    }
}
