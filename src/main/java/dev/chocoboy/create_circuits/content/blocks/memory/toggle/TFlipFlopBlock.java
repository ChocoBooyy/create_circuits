package dev.chocoboy.create_circuits.content.blocks.memory.toggle;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TFlipFlopBlock extends AbstractDeviceBlock {

    public TFlipFlopBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TFlipFlopBE(CircuitsBETypes.T_FLIP_FLOP.get(), pos, state);
    }
}
