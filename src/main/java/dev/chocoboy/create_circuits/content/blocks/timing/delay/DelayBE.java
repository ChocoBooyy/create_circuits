package dev.chocoboy.create_circuits.content.blocks.timing.delay;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class DelayBE extends AbstractDeviceBE implements Adjustable {

    public static final List<Integer> DELAYS = List.of(2, 4, 10, 20, 40, 100, 200);
    public static final int DEFAULT_DELAY = 20;

    private static final String DELAY = "Delay";
    private static final String PENDING = "Pending";
    private static final long UNKNOWN = -1;

    private final Deque<Change> pending = new ArrayDeque<>();
    /** Unknown after loading, until it is needed. */
    private long firstDue = UNKNOWN;
    private int delay = DEFAULT_DELAY;

    private record Change(int strength, int ticks) {}

    public DelayBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getDelay() {
        return delay;
    }

    @Override
    protected void onPlacedOrTurned() {
        // A removed delay may have left a tick here
        if (pending.isEmpty() && level instanceof ServerLevel server) cancelTick(server);
        super.onPlacedOrTurned();
    }

    @Override
    public void onNeighborChanged() {
        if (!(level instanceof ServerLevel server)) return;
        int strength = updateInputs().a();
        if (!pending.isEmpty() && !hasTick(server)) {
            if (server.getBlockTicks().willTickThisTick(worldPosition, getBlockState().getBlock())) {
                // The first change arrives later this tick, so queue behind it
                firstDue = server.getGameTime();
            } else {
                // Placed by a command or another mod without its tick
                scheduleFirst(server);
            }
        }
        if (strength == lastStrength()) return;

        if (pending.isEmpty()) {
            pending.add(new Change(strength, delay));
            scheduleFirst(server);
        } else {
            int wait = delay - ticksUntilLast();
            if (wait > 0) {
                pending.add(new Change(strength, wait));
            } else {
                // Changed again in the same tick, only the last one counts
                Change replaced = pending.removeLast();
                if (strength != lastStrength()) {
                    pending.add(new Change(strength, replaced.ticks()));
                } else if (pending.isEmpty()) {
                    cancelTick(server);
                }
            }
        }
        setChanged();
    }

    @Override
    protected void onScheduledTick() {
        if (pending.isEmpty()) return;
        int strength = pending.removeFirst().strength();
        // Before the output, which can change the input again
        if (!pending.isEmpty()) scheduleFirst((ServerLevel) level);
        setChanged();
        setOutput(strength);
    }

    private void scheduleFirst(ServerLevel server) {
        int wait = pending.getFirst().ticks();
        firstDue = server.getGameTime() + wait;
        cancelTick(server);
        server.scheduleTick(worldPosition, getBlockState().getBlock(), wait);
    }

    private int lastStrength() {
        return pending.isEmpty() ? output : pending.getLast().strength();
    }

    private int ticksUntilFirst() {
        int wait = pending.getFirst().ticks();
        if (level == null) return wait;
        if (firstDue == UNKNOWN) firstDue = level.getGameTime() + wait;
        return (int) Mth.clamp(firstDue - level.getGameTime(), 0, wait);
    }

    private int ticksUntilLast() {
        int ticks = ticksUntilFirst() - pending.getFirst().ticks();
        for (Change change : pending) ticks += change.ticks();
        return ticks;
    }

    /** Drop queued changes so they can't arrive in the wrong order. */
    @Override
    public void step(int direction) {
        delay = DELAYS.get(Math.floorMod(DELAYS.indexOf(delay) + direction, DELAYS.size()));
        pending.clear();
        if (level instanceof ServerLevel server) cancelTick(server);
        setChanged();
        sendToClients();
        onNeighborChanged();
    }

    @Override
    public Component describeSetting() {
        return Component.translatable(CreateCircuits.MOD_ID + ".setting.delay", delay);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.remove(PENDING);
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        compound.putInt(DELAY, delay);
        // Strength and ticks of each change
        int[] saved = new int[pending.size() * 2];
        int i = 0;
        for (Change change : pending) {
            saved[i] = change.strength();
            saved[i + 1] = i == 0 ? Math.max(1, ticksUntilFirst()) : change.ticks();
            i += 2;
        }
        compound.putIntArray(PENDING, saved);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        int savedDelay = compound.getInt(DELAY);
        delay = DELAYS.contains(savedDelay) ? savedDelay : DEFAULT_DELAY;
        pending.clear();
        firstDue = UNKNOWN;
        int[] saved = compound.getIntArray(PENDING);
        for (int i = 0; i + 1 < saved.length; i += 2) {
            pending.add(new Change(Mth.clamp(saved[i], 0, 15), Mth.clamp(saved[i + 1], 1, DELAYS.getLast())));
        }
    }
}
