package dev.chocoboy.create_circuits.content.blocks.comparison.comparator;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class SignalComparatorBE extends AbstractDeviceBE implements Adjustable {

    public static final int MAX_THRESHOLD = 15;
    public static final int DEFAULT_THRESHOLD = 8;

    private static final String THRESHOLD = "Threshold";

    private int threshold = DEFAULT_THRESHOLD;

    public SignalComparatorBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getThreshold() {
        return threshold;
    }

    @Override
    public void onNeighborChanged() {
        if (level == null || level.isClientSide) return;
        setOutput(updateInputs().a() >= threshold ? 15 : 0);
    }

    @Override
    public void step(int direction) {
        threshold = Math.floorMod(threshold - 1 + direction, MAX_THRESHOLD) + 1;
        setChanged();
        sendToClients();
        onNeighborChanged();
    }

    @Override
    public Component describeSetting() {
        return Component.translatable(CreateCircuits.MOD_ID + ".setting.threshold", threshold);
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        compound.putInt(THRESHOLD, threshold);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        int saved = compound.getInt(THRESHOLD);
        threshold = saved >= 1 && saved <= MAX_THRESHOLD ? saved : DEFAULT_THRESHOLD;
    }
}
