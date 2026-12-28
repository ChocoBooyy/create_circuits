package dev.chocoboy.create_circuits.content.blocks.base;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public abstract class SyncedBlockEntity extends BlockEntity {

    private static final String INPUT_A = "InputA";
    private static final String INPUT_B = "InputB";
    private static final String CONTROL = "InputControl";

    @Nullable
    private SignalInputs inputs;

    protected SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (CreateCircuits.isCreateLoaded()) {
            CreateCompat.onCircuitLoaded(level, worldPosition);
        }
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

    private boolean neighborsLoaded() {
        return Direction.Plane.HORIZONTAL.stream().allMatch(side -> level.isLoaded(worldPosition.relative(side)));
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        if (compound.contains(INPUT_A)) {
            inputs = new SignalInputs(compound.getInt(INPUT_A), compound.getInt(INPUT_B), compound.getInt(CONTROL));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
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
