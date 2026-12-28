package dev.chocoboy.create_circuits.content.blocks.base;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import dev.chocoboy.create_circuits.signal.SignalReaders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public abstract class AbstractDeviceBE extends AbstractFlipFlopBE {

    private boolean restored;

    protected AbstractDeviceBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected void onPlacedOrTurned() {
        onNeighborChanged();
    }

    protected void onScheduledTick() {}

    /** Contraptions and schematics place the block first and load its data after, so recheck a tick later. */
    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        if (!(level instanceof ServerLevel server)) return;
        restored = true;
        cancelTick(server);
        server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    final void tick() {
        if (restored) {
            restored = false;
            showOutput();
            onPlacedOrTurned();
        } else {
            onScheduledTick();
        }
    }

    boolean isRestored() {
        return restored;
    }

    protected boolean hasTick(ServerLevel server) {
        return server.getBlockTicks().hasScheduledTick(worldPosition, getBlockState().getBlock());
    }

    protected void cancelTick(ServerLevel server) {
        if (hasTick(server)) server.getBlockTicks().clearArea(new BoundingBox(worldPosition));
    }

    @Override
    protected SignalInputs readInputs() {
        // The block entity's own state is still the old one while turning
        BlockState state = level.getBlockState(worldPosition);
        return SignalReaders.readInputs(level, worldPosition, state.getValue(AbstractDeviceBlock.FACING),
            ((AbstractDeviceBlock) state.getBlock()).isTwoInput());
    }

    protected SignalInputs updateInputs() {
        SignalInputs inputs = readInputs();
        BlockState state = level.getBlockState(worldPosition);
        BlockState shown = ((AbstractDeviceBlock) state.getBlock()).withInputs(state, inputs);
        if (shown != state) level.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS);
        if (rememberInputs(inputs) && CreateCircuits.isCreateLoaded()) {
            sendToClients();
        }
        return inputs;
    }

    protected void sendToClients() {
        BlockState state = level.getBlockState(worldPosition);
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void setOutput(int value) {
        int next = Mth.clamp(value, 0, 15);
        if (next == output) return;
        output = next;
        if (getBlockState().isSignalSource()) countChange();
        setChanged();
        showOutput();
    }

    private void showOutput() {
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof AbstractDeviceBlock block)) return;
        BlockState shown = block.withOutput(state, output);
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS);
        } else {
            sendToClients();
        }
        if (shown.isSignalSource()) {
            level.updateNeighborsAt(worldPosition, block);
            AbstractDeviceBlock.updateOutputSide(level, worldPosition, shown);
            level.updateNeighbourForOutputSignal(worldPosition, block);
        }
    }
}
