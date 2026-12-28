package dev.chocoboy.create_circuits.content.blocks.logic.not;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class NotGateBlock extends AbstractSignalBlock {

    public NotGateBlock(Properties properties) { super(properties); }

    @Override
    protected boolean isTwoInput() {
        return false;
    }

    @Override
    public int compute(int a, int b) {
        return a > 0 ? 0 : 15;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NotGateBE(CircuitsBETypes.NOT_GATE.get(), pos, state);
    }
}
