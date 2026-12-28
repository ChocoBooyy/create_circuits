package dev.chocoboy.create_circuits.content.blocks.arithmetic.min;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MinBlock extends AbstractSignalBlock {

    public MinBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int compute(int a, int b) {
        return Math.min(a, b);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MinBE(CircuitsBETypes.MIN.get(), pos, state);
    }
}
