package dev.chocoboy.create_circuits.content.blocks.logic.selector;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public class SelectorBlock extends AbstractDeviceBlock {

    public SelectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean isTwoInput() {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(INPUT_CONTROL);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SelectorBE(CircuitsBETypes.SELECTOR.get(), pos, state);
    }
}
