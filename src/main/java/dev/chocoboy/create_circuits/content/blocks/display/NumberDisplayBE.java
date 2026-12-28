package dev.chocoboy.create_circuits.content.blocks.display;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import dev.chocoboy.create_circuits.signal.SignalReaders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class NumberDisplayBE extends AbstractDeviceBE {

    public NumberDisplayBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected SignalInputs readInputs() {
        int strongest = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            strongest = Math.max(strongest, SignalReaders.readEffectiveSignal(level, worldPosition.relative(side), side));
        }
        return new SignalInputs(strongest, 0);
    }

    @Override
    public void onNeighborChanged() {
        if (level == null || level.isClientSide()) return;
        setOutput(updateInputs().a());
    }
}
