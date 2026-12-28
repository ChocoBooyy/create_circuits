package dev.chocoboy.create_circuits.content.blocks.timing.pulse;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractEdgeTriggeredBE;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PulseBE extends AbstractEdgeTriggeredBE {

    /** One redstone tick. */
    public static final int LENGTH = 2;

    public PulseBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void onPlacedOrTurned() {
        // A removed pulse may have left a tick here
        if (output == 0 && level instanceof ServerLevel server) cancelTick(server);
        super.onPlacedOrTurned();
    }

    @Override
    protected void onInputs(SignalInputs inputs, boolean triggered) {
        ServerLevel server = (ServerLevel) level;
        boolean starts = triggered && output == 0;
        // Placed by a command or another mod without its tick
        if ((starts || output > 0) && !hasTick(server)) {
            server.scheduleTick(worldPosition, getBlockState().getBlock(), LENGTH);
        }
        if (starts) setOutput(15);
    }

    @Override
    protected void onScheduledTick() {
        setOutput(0);
    }
}
