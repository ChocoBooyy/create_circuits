package dev.chocoboy.create_circuits.content.blocks.logic.nand;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class NandGateBlock extends AbstractSignalBlock {

    public NandGateBlock(Properties properties) { super(properties); }

    @Override
    public int compute(int a, int b) {
        return (a > 0 && b > 0) ? 0 : 15;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NandGateBE(CircuitsBETypes.NAND_GATE.get(), pos, state);
    }
}
