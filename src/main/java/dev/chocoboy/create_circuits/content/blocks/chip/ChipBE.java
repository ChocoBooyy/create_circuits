package dev.chocoboy.create_circuits.content.blocks.chip;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.SyncedBlockEntity;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import dev.chocoboy.create_circuits.signal.SignalInputs;
import dev.chocoboy.create_circuits.signal.SignalReaders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** All ticks inside the chip share one block tick. */
public class ChipBE extends SyncedBlockEntity {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String DESIGN = "Design";
    private static final String SIGNALS = "Signals";
    private static final String STATE = "State";

    @Nullable
    private ChipDesign design;
    @Nullable
    private ChipSimulation simulation;
    private int[] signals = new int[4];

    @Nullable
    private CompoundTag savedState;
    private boolean restored;
    /** The game times a loaded block tick differently, so that tick decides when the first one inside runs. */
    private boolean resumed;
    private long resumedFor;
    private long simulatedUntil;
    private long scheduledFor;

    public ChipBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public ChipDesign getDesign() {
        return design;
    }

    public Component getName() {
        Component name = components().get(DataComponents.CUSTOM_NAME);
        return name != null ? name : getBlockState().getBlock().getName();
    }

    private Direction facing() {
        // The block entity's own state is still the old one while turning
        return (level == null ? getBlockState() : level.getBlockState(worldPosition)).getOptionalValue(ChipBlock.FACING)
            .orElse(getBlockState().getValue(ChipBlock.FACING));
    }

    public int getSignal(Direction side) {
        return design == null ? 0 : signals[design.toInside(side, facing()).get2DDataValue()];
    }

    boolean isStrong(Direction side) {
        if (design == null) return false;
        Direction inside = design.toInside(side, facing());
        return design.hasPort(inside) && !design.isWirePort(inside);
    }

    @Override
    public int getOutput() {
        if (design == null) return 0;
        int strongest = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (design.isOutput(side)) strongest = Math.max(strongest, signals[side.get2DDataValue()]);
        }
        return strongest;
    }

    @Override
    protected SignalInputs readInputs() {
        return SignalInputs.NONE;
    }

    private void setDesign(@Nullable ChipDesign next) {
        design = next;
        simulation = null;
        savedState = null;
        signals = new int[4];
        if (level instanceof ServerLevel server) start(server);
    }

    private void start(ServerLevel server) {
        resumed = false;
        cancelTick(server);
        if (design == null) return;
        simulation = new ChipSimulation(design, server.getRandom());
        simulatedUntil = server.getGameTime();
        if (savedState == null || !simulation.load(savedState, signals)) {
            simulation = new ChipSimulation(design, server.getRandom());
            for (Direction side : Direction.Plane.HORIZONTAL) {
                signals[side.get2DDataValue()] = isInput(side) ? readInput(side) : 0;
            }
            simulation.start(signals);
        }
        savedState = null;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        resume();
    }

    /** The first block tick or update can come before onLoad. */
    private void resume() {
        if (!(level instanceof ServerLevel server) || design == null || simulation != null || restored) return;
        ChipSimulation saved = new ChipSimulation(design, server.getRandom());
        if (savedState != null && saved.load(savedState, signals)) {
            simulation = saved;
            savedState = null;
            simulatedUntil = server.getGameTime();
            resumed = hasTick(server) && simulation.ticksUntilNext() != Long.MAX_VALUE;
            resumedFor = simulation.now() + simulation.ticksUntilNext();
        } else {
            start(server);
        }
        ChipTicks.add(server, worldPosition);
    }

    private boolean isInput(Direction inside) {
        return design.hasPort(inside) && !design.isOutput(inside);
    }

    private int readInput(Direction inside) {
        Direction side = design.toOutside(inside, facing());
        BlockPos neighbor = worldPosition.relative(side);
        if (!level.isLoaded(neighbor)) return signals[inside.get2DDataValue()];
        if (!design.isWirePort(inside)) return SignalReaders.readEffectiveSignal(level, neighbor, side);
        // Wires don't read comparator outputs
        return Mth.clamp(Math.max(level.getSignal(neighbor, side), SignalReaders.readExtraSources(level, neighbor)), 0, 15);
    }

    void onNeighborChanged() {
        resume();
        if (simulation == null || restored) return;
        advance();
        boolean changed = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!isInput(side)) continue;
            int strength = readInput(side);
            if (strength == signals[side.get2DDataValue()]) continue;
            signals[side.get2DDataValue()] = strength;
            simulation.setInput(side, strength);
            changed = true;
        }
        if (changed) settle(true);
    }

    void onTurned() {
        onNeighborChanged();
    }

    void tick() {
        if (!(level instanceof ServerLevel server)) return;
        if (restored) {
            restored = false;
            start(server);
            showSignals(true);
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            ChipBlock.updateOutputSides(level, worldPosition, level.getBlockState(worldPosition));
            ChipTicks.add(server, worldPosition);
            onNeighborChanged();
            return;
        }
        if (simulation == null) {
            resume();
            if (simulation == null) return;
            resumed = true;
        }
        if (resumed) {
            resumed = false;
            simulation.advanceToNextTick();
            simulatedUntil = server.getGameTime();
        } else {
            advance();
        }
        simulation.runDueTicks();
        settle(false);
    }

    void passOnChangedWires() {
        if (simulation != null) simulation.passOnChangedWires();
    }

    void takeReadyWires() {
        if (simulation != null) simulation.takeReadyWires();
    }

    void solveWires() {
        if (simulation == null || restored) return;
        advance();
        simulation.solveWires();
        simulation.runHeldCells();
        settle(false);
    }

    private void advance() {
        long time = level.getGameTime();
        simulation.advance(time - simulatedUntil);
        simulatedUntil = time;
    }

    private void settle(boolean inputsChanged) {
        ServerLevel server = (ServerLevel) level;
        if (simulation.hasWorkForNextTick()) ChipTicks.add(server, worldPosition);
        scheduleNextTick(server);

        List<Direction> changed = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!design.isOutput(side)) continue;
            int strength = simulation.getOutput(side);
            if (strength == signals[side.get2DDataValue()]) continue;
            signals[side.get2DDataValue()] = strength;
            changed.add(side);
        }
        if (!changed.isEmpty()) countChange();
        setChanged();
        if (!inputsChanged && changed.isEmpty()) return;
        showSignals(!changed.isEmpty() || CreateCircuits.isCreateLoaded());

        Direction facing = facing();
        Block block = getBlockState().getBlock();
        for (Direction inside : changed) {
            BlockPos neighbor = worldPosition.relative(design.toOutside(inside, facing));
            if (!level.isLoaded(neighbor)) continue;
            level.neighborChanged(neighbor, block, worldPosition);
            if (!design.isWirePort(inside)) level.updateNeighborsAt(neighbor, block);
        }
    }

    private void showSignals(boolean send) {
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof ChipBlock)) return;
        BlockState shown = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            ChipSide look = design == null || !design.hasPort(side) ? ChipSide.NONE
                : ChipSide.of(design.isOutput(side), signals[side.get2DDataValue()] > 0);
            shown = shown.setValue(ChipBlock.property(side, design == null ? Direction.SOUTH : design.facing()), look);
        }
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS);
        } else if (send) {
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private boolean hasTick(ServerLevel server) {
        return server.getBlockTicks().hasScheduledTick(worldPosition, getBlockState().getBlock());
    }

    private void cancelTick(ServerLevel server) {
        if (hasTick(server)) server.getBlockTicks().clearArea(new BoundingBox(worldPosition));
    }

    private void scheduleNextTick(ServerLevel server) {
        long wait = simulation.ticksUntilNext();
        if (resumed) {
            if (hasTick(server) && simulation.now() + wait == resumedFor) return;
            resumed = false;
        }
        Block block = getBlockState().getBlock();
        if (wait == Long.MAX_VALUE) {
            cancelTick(server);
        } else if (wait <= 0) {
            // It is due now, unless its block tick got lost
            if (!hasTick(server) && !server.getBlockTicks().willTickThisTick(worldPosition, block)) {
                scheduledFor = server.getGameTime() + 1;
                server.scheduleTick(worldPosition, block, 1);
            }
        } else if (!hasTick(server) || scheduledFor != server.getGameTime() + wait) {
            cancelTick(server);
            scheduledFor = server.getGameTime() + wait;
            server.scheduleTick(worldPosition, block, (int) wait);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        setDesign(input.get(CircuitsComponents.CHIP_DESIGN.get()));
        if (level instanceof ServerLevel && simulation != null) {
            settle(true);
            showSignals(true);
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(CircuitsComponents.CHIP_DESIGN.get(), design);
    }

    @Override
    @SuppressWarnings("deprecation") // vanilla has no replacement yet
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(DESIGN);
        tag.remove(SIGNALS);
        tag.remove(STATE);
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        if (design == null) return;
        compound.put(DESIGN, ChipDesign.CODEC.encodeStart(NbtOps.INSTANCE, design).getOrThrow());
        compound.putIntArray(SIGNALS, signals);
        if (simulation != null) {
            if (level instanceof ServerLevel) advance();
            compound.put(STATE, simulation.save());
        } else if (savedState != null) {
            compound.put(STATE, savedState);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        design = compound.contains(DESIGN) ? ChipDesign.CODEC.parse(NbtOps.INSTANCE, compound.get(DESIGN))
            .resultOrPartial(error -> LOGGER.warn("The circuit in the chip at {} cannot be read: {}", worldPosition, error)).orElse(null) : null;
        int[] saved = compound.getIntArray(SIGNALS);
        signals = new int[4];
        for (int i = 0; i < Math.min(saved.length, 4); i++) signals[i] = Mth.clamp(saved[i], 0, 15);
        simulation = null;
        savedState = compound.contains(STATE) ? compound.getCompound(STATE) : null;
        if (level instanceof ServerLevel server) {
            restored = true;
            cancelTick(server);
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.remove(STATE);
        return tag;
    }
}
