package dev.chocoboy.create_circuits.content.blocks.logic.or;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class OrGateBlock extends AbstractSignalBlock {

    public OrGateBlock(Properties properties) { super(properties); }

    @Override
    public int compute(int a, int b) {
        return (a > 0 || b > 0) ? 15 : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OrGateBE(CircuitsBETypes.OR_GATE.get(), pos, state);
    }
}
