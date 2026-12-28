package dev.chocoboy.create_circuits.content.blocks.logic.xor;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class XorGateBlock extends AbstractSignalBlock {

    public XorGateBlock(Properties properties) { super(properties); }

    @Override
    public int compute(int a, int b) {
        return ((a > 0) != (b > 0)) ? 15 : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new XorGateBE(CircuitsBETypes.XOR_GATE.get(), pos, state);
    }
}
