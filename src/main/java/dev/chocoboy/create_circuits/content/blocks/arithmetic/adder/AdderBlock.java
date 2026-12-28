package dev.chocoboy.create_circuits.content.blocks.arithmetic.adder;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class AdderBlock extends AbstractSignalBlock {

    public AdderBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int compute(int a, int b) {
        return Math.min(15, a + b);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdderBE(CircuitsBETypes.ADDER.get(), pos, state);
    }
}
