package dev.chocoboy.create_circuits.content.blocks.values.randomizer;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class RandomizerBlock extends AbstractDeviceBlock {

    public RandomizerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RandomizerBE(CircuitsBETypes.RANDOMIZER.get(), pos, state);
    }
}
