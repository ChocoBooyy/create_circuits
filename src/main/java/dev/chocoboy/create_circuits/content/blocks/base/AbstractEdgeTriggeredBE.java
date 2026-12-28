package dev.chocoboy.create_circuits.content.blocks.base;

import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class AbstractEdgeTriggeredBE extends AbstractDeviceBE {

    private static final String WAS_ON = "WasOn";

    /** Saved, so an input that stays on is not a new pulse after loading. */
    private boolean wasOn;

    protected AbstractEdgeTriggeredBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract void onInputs(SignalInputs inputs, boolean triggered);

    protected int getTrigger(SignalInputs inputs) {
        return inputs.a();
    }

    @Override
    public void onNeighborChanged() {
        if (level == null || level.isClientSide) return;
        SignalInputs inputs = updateInputs();
        onInputs(inputs, rememberInput(inputs));
    }

    @Override
    protected void onPlacedOrTurned() {
        SignalInputs inputs = updateInputs();
        rememberInput(inputs);
        onInputs(inputs, false);
    }

    private boolean rememberInput(SignalInputs inputs) {
        boolean on = getTrigger(inputs) > 0;
        if (on == wasOn) return false;
        wasOn = on;
        setChanged();
        return on;
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        compound.putBoolean(WAS_ON, wasOn);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        wasOn = compound.getBoolean(WAS_ON);
    }
}
