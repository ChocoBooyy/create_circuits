package dev.chocoboy.create_circuits.content.blocks.logic.selector;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SelectorBlock extends AbstractDeviceBlock {

    public SelectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SelectorBE(CircuitsBETypes.SELECTOR.get(), pos, state);
    }
}
