package dev.chocoboy.create_circuits.compat.create.clutch;

import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.transmission.SplitShaftBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.tools.GoggleLines;
import dev.chocoboy.create_circuits.compat.create.tools.GoggleText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class LogicClutchBlockEntity extends SplitShaftBlockEntity implements GoggleLines {

    /** Stops a clutch that feeds its own input from flipping rapidly. */
    public static final int MIN_TICKS_BETWEEN_SWITCHES = 10;

    private static final String INPUT_A = "InputA";
    private static final String INPUT_B = "InputB";

    private ScrollOptionBehaviour<LogicOperation> operation;
    private boolean inputA;
    private boolean inputB;

    /** Starts true so the inputs are read after placing and loading. */
    private boolean inputsChanged = true;
    private boolean reattach;
    private int ticksUntilSwitch;

    public LogicClutchBlockEntity(BlockPos pos, BlockState state) {
        super(CreateCircuitsBlocks.LOGIC_CLUTCH_BE.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        operation = new ScrollOptionBehaviour<>(LogicOperation.class,
            Component.translatable(CreateCircuits.MOD_ID + ".logic_clutch.title"), this,
            new CenteredSideValueBoxTransform((state, side) -> side.getAxis().isVertical()));
        operation.withCallback(value -> onInputsChanged());
        behaviours.add(operation);
    }

    void onInputsChanged() {
        inputsChanged = true;
    }

    private boolean isEngaged() {
        return getBlockState().getValue(LogicClutchBlock.ENGAGED);
    }

    @Override
    public float getRotationSpeedModifier(Direction face) {
        return hasSource() && face != getSourceFacing() && !isEngaged() ? 0 : 1;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) return;
        if (reattach) {
            reattach = false;
            RotationPropagator.handleAdded(level, worldPosition, this);
        }
        if (ticksUntilSwitch > 0) ticksUntilSwitch--;
        if (inputsChanged && ticksUntilSwitch == 0) {
            inputsChanged = false;
            update();
        }
    }

    private void update() {
        Direction side = getBlockState().getValue(LogicClutchBlock.HORIZONTAL_AXIS) == Direction.Axis.X
            ? Direction.NORTH : Direction.EAST;
        boolean a = isPowered(side);
        boolean b = isPowered(side.getOpposite());
        if (a != inputA || b != inputB) {
            inputA = a;
            inputB = b;
            sendData();
        }
        boolean engaged = operation.get().test(a, b);
        if (engaged != isEngaged()) {
            switchTo(engaged);
        }
    }

    private boolean isPowered(Direction side) {
        return level.getSignal(worldPosition.relative(side), side) > 0;
    }

    /** Same steps as Create's clutch, reconnecting waits a tick. */
    private void switchTo(boolean engaged) {
        level.setBlock(worldPosition, getBlockState().setValue(LogicClutchBlock.ENGAGED, engaged),
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        RotationPropagator.handleRemoved(level, worldPosition, this);
        reattach = engaged;
        ticksUntilSwitch = MIN_TICKS_BETWEEN_SWITCHES;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket) {
            tag.putBoolean(INPUT_A, inputA);
            tag.putBoolean(INPUT_B, inputB);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket) {
            inputA = tag.getBoolean(INPUT_A);
            inputB = tag.getBoolean(INPUT_B);
        }
    }

    @Override
    public List<MutableComponent> getGoggleLines() {
        boolean result = operation.get().test(inputA, inputB);
        String[] sides = getBlockState().getValue(LogicClutchBlock.HORIZONTAL_AXIS) == Direction.Axis.X
            ? new String[] {"north_input", "south_input"} : new String[] {"east_input", "west_input"};
        return List.of(
            getBlockState().getBlock().getName(),
            GoggleText.value(sides[0], GoggleText.onOff(inputA)),
            GoggleText.value(sides[1], GoggleText.onOff(inputB)),
            GoggleText.value("shaft", GoggleText.text(isEngaged() ? "connected" : "disconnected")),
            GoggleText.text("formula." + operation.get().id(), GoggleText.onOff(inputA), GoggleText.onOff(inputB),
                GoggleText.onOff(result)).withStyle(ChatFormatting.GOLD));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.show(tooltip, getGoggleLines());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
