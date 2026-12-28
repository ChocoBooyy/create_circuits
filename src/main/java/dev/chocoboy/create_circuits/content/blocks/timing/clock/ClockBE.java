package dev.chocoboy.create_circuits.content.blocks.timing.clock;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.ticks.LevelTicks;

import java.util.List;

/** Scheduled ticks are saved with the chunk, so the clock pauses while unloaded. */
public class ClockBE extends AbstractDeviceBE implements Adjustable {

    public static final List<Integer> PERIODS = List.of(4, 10, 20, 40, 100, 200);
    public static final int DEFAULT_PERIOD = 20;

    private static final String PERIOD = "Period";

    private int period = DEFAULT_PERIOD;

    public ClockBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getPeriod() {
        return period;
    }

    @Override
    protected void onPlacedOrTurned() {
        // A removed clock may have left a tick here
        if (level instanceof ServerLevel server) cancelTick(server);
        super.onPlacedOrTurned();
    }

    @Override
    public void onNeighborChanged() {
        if (!(level instanceof ServerLevel server)) return;
        LevelTicks<Block> ticks = server.getBlockTicks();
        Block block = getBlockState().getBlock();
        if (updateInputs().a() > 0) {
            cancelTick(server);
            setOutput(0);
        } else if (!ticks.hasScheduledTick(worldPosition, block)) {
            level.scheduleTick(worldPosition, block, 1);
        }
    }

    @Override
    protected void onScheduledTick() {
        if (updateInputs().a() > 0) {
            setOutput(0);
            return;
        }
        // Before the output, which can change the input again
        scheduleSwitch((ServerLevel) level);
        setOutput(output > 0 ? 0 : 15);
    }

    private void scheduleSwitch(ServerLevel server) {
        cancelTick(server);
        server.scheduleTick(worldPosition, getBlockState().getBlock(), period / 2);
    }

    private void cancelTick(ServerLevel server) {
        if (server.getBlockTicks().hasScheduledTick(worldPosition, getBlockState().getBlock())) {
            server.getBlockTicks().clearArea(new BoundingBox(worldPosition));
        }
    }

    @Override
    public void step(int direction) {
        period = PERIODS.get(Math.floorMod(PERIODS.indexOf(period) + direction, PERIODS.size()));
        setChanged();
        sendToClients();
        if (level instanceof ServerLevel server && updateInputs().a() == 0) {
            scheduleSwitch(server);
        }
    }

    @Override
    public Component describeSetting() {
        return Component.translatable(CreateCircuits.MOD_ID + ".setting.period", period);
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        compound.putInt(PERIOD, period);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        int saved = compound.getInt(PERIOD);
        period = PERIODS.contains(saved) ? saved : DEFAULT_PERIOD;
    }
}
