package dev.chocoboy.create_circuits.signal;

import dev.chocoboy.create_circuits.util.DirectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class SignalReaders {

    private static final List<SignalSource> EXTRA_SOURCES = new CopyOnWriteArrayList<>();

    private SignalReaders() {}

    /** Used by mod compatibility. */
    public static void addSource(SignalSource source) {
        EXTRA_SOURCES.add(source);
    }

    public static SignalInputs readInputs(Level level, BlockPos pos, Direction facing, boolean twoInput) {
        if (twoInput) {
            Direction left = DirectionHelper.getLeft(facing);
            Direction right = DirectionHelper.getRight(facing);
            // A is viewer-left (block at 'right' relative to facing), B is viewer-right (block at 'left')
            int a = readEffectiveSignal(level, pos.relative(right), right);
            int b = readEffectiveSignal(level, pos.relative(left), left);
            return new SignalInputs(a, b);
        }

        // The output is opposite 'facing', so the input is on the 'facing' side
        int a = readEffectiveSignal(level, pos.relative(facing), facing);
        return new SignalInputs(a, 0);
    }

    public static int readEffectiveSignal(Level level, BlockPos neighborPos, Direction side) {
        BlockState neighborState = level.getBlockState(neighborPos);
        int weak = level.getSignal(neighborPos, side);
        int direct = level.getDirectSignal(neighborPos, side);
        int analog = neighborState.hasAnalogOutputSignal()
                ? neighborState.getAnalogOutputSignal(level, neighborPos)
                : 0;

        int max = Math.max(Math.max(weak, direct), analog);
        return Mth.clamp(Math.max(max, readExtraSources(level, neighborPos)), 0, 15);
    }

    public static int readExtraSources(Level level, BlockPos pos) {
        int max = 0;
        for (SignalSource source : EXTRA_SOURCES) {
            max = Math.max(max, source.getSignal(level, pos));
        }
        return Mth.clamp(max, 0, 15);
    }
}
