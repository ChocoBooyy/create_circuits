package dev.chocoboy.create_circuits.compat.create.threshold;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.chocoboy.create_circuits.compat.create.CreateSignalHelper;
import dev.chocoboy.create_circuits.compat.create.MachineWatcher;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.tools.GoggleLines;
import dev.chocoboy.create_circuits.compat.create.tools.GoggleText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class KineticThresholdBlockEntity extends SmartBlockEntity implements GoggleLines {

    private static final String MEASURED = "Measured";

    private ThresholdBehaviour setting;
    private int measured;

    public KineticThresholdBlockEntity(BlockPos pos, BlockState state) {
        super(CreateCircuitsBlocks.KINETIC_THRESHOLD_BE.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        setting = new ThresholdBehaviour(this);
        behaviours.add(setting);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        MachineWatcher.onCircuitLoaded(level, worldPosition);
    }

    boolean measure(Direction side) {
        float value = 0;
        if (level.getBlockEntity(worldPosition.relative(side)) instanceof KineticBlockEntity machine) {
            value = setting.isStress() ? CreateSignalHelper.getStressRatio(machine) * 100 : Math.abs(machine.getSpeed());
        }
        // Round down so the goggles never show the setting too early
        int next = Mth.floor(value + 0.001f);
        if (next != measured) {
            measured = next;
            sendData();
        }
        return measured >= setting.getValue();
    }

    void onSettingChanged() {
        setChanged();
        sendData();
        if (level != null && !level.isClientSide) {
            BlockState state = level.getBlockState(worldPosition);
            if (state.getBlock() instanceof KineticThresholdBlock block) {
                block.refresh(state, level, worldPosition);
            }
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket) {
            tag.putInt(MEASURED, measured);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket) {
            measured = tag.getInt(MEASURED);
        }
    }

    @Override
    public List<MutableComponent> getGoggleLines() {
        boolean powered = getBlockState().getValue(KineticThresholdBlock.POWERED);
        String unit = setting.isStress() ? "percent" : "rpm";
        return List.of(
            getBlockState().getBlock().getName(),
            GoggleText.value(setting.isStress() ? "stress" : "speed", GoggleText.text(unit, measured)),
            GoggleText.value("threshold", GoggleText.text(unit, setting.getValue())),
            GoggleText.value("output", powered ? 15 : 0),
            GoggleText.text(powered ? "formula.reached" : "formula.not_reached", measured, setting.getValue())
                .withStyle(ChatFormatting.GOLD));
    }
}
