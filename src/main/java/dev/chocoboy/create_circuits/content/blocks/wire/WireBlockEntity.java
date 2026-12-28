package dev.chocoboy.create_circuits.content.blocks.wire;

import dev.chocoboy.create_circuits.content.blocks.base.SyncedBlockEntity;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** No signal goes back into dust that feeds the wire, or the dust would never turn off. */
public class WireBlockEntity extends SyncedBlockEntity {

    private static final String MUTED = "Muted";

    private int muted;

    public WireBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) WireNetworks.onLoaded(server, worldPosition);
    }

    boolean isMuted(Direction side) {
        return (muted & bit(side)) != 0;
    }

    static int bit(Direction side) {
        return 1 << side.get2DDataValue();
    }

    int getMuted() {
        return muted;
    }

    void setMuted(int sides) {
        muted = sides;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        if (muted != 0) compound.putInt(MUTED, muted);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        muted = compound.getInt(MUTED);
    }

    public int getPower(Direction.Axis axis) {
        BlockState state = getBlockState();
        return state.getBlock() instanceof AbstractWireBlock wire ? wire.getPower(state, axis) : 0;
    }

    @Override
    public int getOutput() {
        return Math.max(getPower(Direction.Axis.X), getPower(Direction.Axis.Z));
    }

    @Override
    protected SignalInputs readInputs() {
        return new SignalInputs(getPower(Direction.Axis.Z), getPower(Direction.Axis.X));
    }

    @Override
    public SignalInputs getInputs() {
        return readInputs();
    }
}
