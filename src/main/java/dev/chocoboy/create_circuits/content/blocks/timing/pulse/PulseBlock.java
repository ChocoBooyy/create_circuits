package dev.chocoboy.create_circuits.content.blocks.timing.pulse;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PulseBlock extends AbstractDeviceBlock {

    public PulseBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PulseBE(CircuitsBETypes.PULSE.get(), pos, state);
    }
}
