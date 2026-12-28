package dev.chocoboy.create_circuits.content.blocks.arithmetic.subtractor;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SubtractorBlock extends AbstractSignalBlock {

    public SubtractorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int compute(int a, int b) {
        return Math.max(0, a - b);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SubtractorBE(CircuitsBETypes.SUBTRACTOR.get(), pos, state);
    }
}
