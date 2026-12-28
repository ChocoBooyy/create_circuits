package dev.chocoboy.create_circuits.content.blocks.logic.selector;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import dev.chocoboy.create_circuits.signal.SignalReaders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class SelectorBE extends AbstractDeviceBE {

    public SelectorBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean isTwoInput() {
        return true;
    }

    @Override
    protected SignalInputs readInputs() {
        Direction back = level.getBlockState(worldPosition).getValue(AbstractDeviceBlock.FACING);
        return super.readInputs().withControl(
            SignalReaders.readEffectiveSignal(level, worldPosition.relative(back), back));
    }

    @Override
    public void onNeighborChanged() {
        if (level == null || level.isClientSide) return;
        SignalInputs inputs = updateInputs();
        setOutput(inputs.control() > 0 ? inputs.b() : inputs.a());
    }
}
