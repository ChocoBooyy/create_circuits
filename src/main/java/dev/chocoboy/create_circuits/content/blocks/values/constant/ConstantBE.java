package dev.chocoboy.create_circuits.content.blocks.values.constant;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ConstantBE extends AbstractDeviceBE implements Adjustable {

    public static final int MAX_VALUE = 15;
    public static final int DEFAULT_VALUE = 15;

    private static final String VALUE = "Value";

    private int value = DEFAULT_VALUE;

    public ConstantBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getValue() {
        return value;
    }

    @Override
    protected SignalInputs readInputs() {
        return SignalInputs.NONE;
    }

    @Override
    public void onNeighborChanged() {
        if (level == null || level.isClientSide) return;
        setOutput(value);
    }

    @Override
    public void step(int direction) {
        value = Math.floorMod(value + direction, MAX_VALUE + 1);
        setChanged();
        onNeighborChanged();
    }

    @Override
    public Component describeSetting() {
        return Component.translatable(CreateCircuits.MOD_ID + ".setting.constant", value);
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        compound.putInt(VALUE, value);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        // 0 is a real value, so check if it is missing
        value = compound.contains(VALUE) ? Mth.clamp(compound.getInt(VALUE), 0, MAX_VALUE) : DEFAULT_VALUE;
    }
}
