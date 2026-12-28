package dev.chocoboy.create_circuits.content.blocks.logic.and;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class AndGateBlock extends AbstractSignalBlock {

    public AndGateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int compute(int a, int b) {
        return (a > 0 && b > 0) ? 15 : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AndGateBE(CircuitsBETypes.AND_GATE.get(), pos, state);
    }
}
