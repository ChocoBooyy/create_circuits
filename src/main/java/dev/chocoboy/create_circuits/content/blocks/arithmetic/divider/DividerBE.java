package dev.chocoboy.create_circuits.content.blocks.arithmetic.divider;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBE;
import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class DividerBE extends AbstractDeviceBE implements Adjustable {

    private static final String MODE = "Mode";

    private DividerMode mode = DividerMode.QUOTIENT;

    public DividerBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public DividerMode getMode() {
        return mode;
    }

    @Override
    public void onNeighborChanged() {
        if (level == null || level.isClientSide()) return;
        SignalInputs inputs = updateInputs();
        setOutput(mode.compute(inputs.a(), inputs.b()));
    }

    @Override
    public void step(int direction) {
        mode = mode.next(direction);
        setChanged();
        sendToClients();
        onNeighborChanged();
    }

    @Override
    public Component describeSetting() {
        return Component.translatable(CreateCircuits.MOD_ID + ".setting.divider", mode.getDisplayName());
    }

    @Override
    protected void saveAdditional(ValueOutput data) {
        super.saveAdditional(data);
        data.putString(MODE, mode.getSerializedName());
    }

    @Override
    protected void loadAdditional(ValueInput data) {
        super.loadAdditional(data);
        mode = DividerMode.byName(data.getStringOr(MODE, ""));
    }
}
