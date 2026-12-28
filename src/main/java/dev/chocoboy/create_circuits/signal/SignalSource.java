package dev.chocoboy.create_circuits.signal;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

@FunctionalInterface
public interface SignalSource {

    int getSignal(Level level, BlockPos pos);
}
