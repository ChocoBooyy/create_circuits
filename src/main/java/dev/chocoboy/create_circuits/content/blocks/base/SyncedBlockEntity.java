package dev.chocoboy.create_circuits.content.blocks.base;

import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public abstract class SyncedBlockEntity extends BlockEntity {

    private static final String INPUT_A = "InputA";
    private static final String INPUT_B = "InputB";
    private static final String CONTROL = "InputControl";

    private static final String HELD = "Held";

    @Nullable
    private SignalInputs inputs;

    private final LoopGuard loopGuard = new LoopGuard();
    /** Saved, so a loop goes on after loading. */
    private boolean held;
    private long heldAt;

    protected SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (held && level instanceof ServerLevel server) HeldCircuits.add(server, worldPosition);
    }

    public abstract int getOutput();

    protected abstract SignalInputs readInputs();

    public SignalInputs getInputs() {
        if (inputs == null) {
            if (!(level instanceof ServerLevel) || !neighborsLoaded()) return SignalInputs.NONE;
            inputs = readInputs();
        }
        return inputs;
    }

    protected boolean rememberInputs(SignalInputs next) {
        boolean changed = !next.equals(inputs);
        inputs = next;
        return changed;
    }

    protected void countChange() {
        loopGuard.onChanged(level.getGameTime());
    }

    boolean mustWait() {
        if (!(level instanceof ServerLevel server) || !loopGuard.mustWait(level.getGameTime())) return false;
        held = true;
        heldAt = level.getGameTime();
        HeldCircuits.add(server, worldPosition);
        return true;
    }

    void releaseIfDue(ServerLevel server) {
        if (!held) return;
        if (heldAt == server.getGameTime()) {
            HeldCircuits.add(server, worldPosition);
            return;
        }
        held = false;
        BlockState state = server.getBlockState(worldPosition);
        if (state.getBlock() instanceof CircuitBlock circuit) circuit.react(state, server, worldPosition);
    }

    private boolean neighborsLoaded() {
        return Direction.Plane.HORIZONTAL.stream().allMatch(side -> level.isLoaded(worldPosition.relative(side)));
    }

    @Override
    protected void saveAdditional(ValueOutput data) {
        super.saveAdditional(data);
        if (held) data.putBoolean(HELD, true);
    }

    @Override
    protected void loadAdditional(ValueInput data) {
        super.loadAdditional(data);
        held = data.getBooleanOr(HELD, false);
        if (held && level instanceof ServerLevel server) HeldCircuits.add(server, worldPosition);
        data.getInt(INPUT_A).ifPresent(a ->
            inputs = new SignalInputs(a, data.getIntOr(INPUT_B, 0), data.getIntOr(CONTROL, 0)));
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        SignalInputs current = getInputs();
        tag.putInt(INPUT_A, current.a());
        tag.putInt(INPUT_B, current.b());
        tag.putInt(CONTROL, current.control());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
