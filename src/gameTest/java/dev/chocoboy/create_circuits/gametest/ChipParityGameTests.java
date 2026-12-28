package dev.chocoboy.create_circuits.gametest;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractEdgeTriggeredBE;
import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import dev.chocoboy.create_circuits.content.blocks.base.CircuitBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBE;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipDesign;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPacking;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.latch.SRLatchBE;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.content.blocks.wire.AbstractWireBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChipParityGameTests {

    /** On its own, some wire tests update every wire in the world mid tick. */
    private static final String BATCH = "chip_parity";

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int SETTLE_TICKS = 16;
    private static final int QUIET_TICKS = 6;
    private static final int TICKS = 120;

    private static final List<Block> CIRCUITS = CircuitsBlocks.getAllBlocks().stream().<Block>map(block -> block.get())
        .filter(block -> !(block instanceof ChipBlock) && !(block instanceof AbstractWireBlock) && block != CircuitsBlocks.RANDOMIZER.get()).toList();

    private static boolean remembers(@Nullable BlockEntity be) {
        return be instanceof AbstractEdgeTriggeredBE || be instanceof ClockBE || be instanceof DelayBE || be instanceof SRLatchBE;
    }

    private static final class Pair {

        final ServerLevel level;
        final RandomSource random;
        final String name;
        final BlockPos origin;
        final BlockPos chip;
        final int width;
        final int depth;
        final BlockState[] states;
        final int[] steps;
        final int[] ports = new int[4];
        final boolean[] sources = new boolean[4];
        final int[] strengths = new int[4];
        Direction chipFacing;
        ChipDesign design;
        final List<String> trace = new ArrayList<>();
        List<Integer> lastOutputs = List.of();
        int quietFor;
        boolean skipped;
        boolean outputsChanged;

        Pair(ServerLevel level, long seed, BlockPos corner, int maxSize, Predicate<Block> allowed) {
            this.level = level;
            this.random = RandomSource.create(seed);
            this.name = "circuit " + seed;
            this.origin = corner.offset(1, 0, 1);
            this.width = 1 + random.nextInt(maxSize);
            this.depth = 1 + random.nextInt(maxSize);
            this.chip = origin.offset(maxSize + 3, 0, 2);
            this.states = new BlockState[width * depth];
            this.steps = new int[states.length];
            List<Block> circuits = CIRCUITS.stream().filter(allowed).toList();
            for (int i = 0; i < 4; i++) {
                Direction side = Direction.from2DDataValue(i);
                boolean alongX = side.getAxis() == Direction.Axis.Z;
                int along = random.nextInt(alongX ? width : depth);
                int across = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0 : (alongX ? depth : width) - 1;
                ports[i] = random.nextInt(8) == 0 ? -1 : alongX ? across * width + along : along * width + across;
                sources[i] = random.nextInt(5) < 3;
                strengths[i] = randomStrength();
            }
            for (int i = 0; i < states.length; i++) {
                if (random.nextInt(8) == 0) continue;
                states[i] = randomState(circuits, i);
                steps[i] = random.nextInt(4);
            }
            breakLoops();
        }

        int randomStrength() {
            return random.nextInt(3) == 0 ? 0 : 1 + random.nextInt(15);
        }

        private BlockState randomState(List<Block> circuits, int cell) {
            int kind = random.nextInt(10);
            if (kind < 4) return (kind == 0 ? CircuitsBlocks.WIRE_CROSSING : CircuitsBlocks.CIRCUIT_WIRE).get().defaultBlockState();
            Block block = circuits.get(random.nextInt(circuits.size()));
            List<Direction> facings = Direction.Plane.HORIZONTAL.stream().filter(facing -> {
                Direction side = facing.getOpposite();
                int port = ports[side.get2DDataValue()];
                return block instanceof NumberDisplayBlock || beside(cell, side) >= 0 || port == cell || port < 0 && !otherOutput(cell, side);
            }).toList();
            return facings.isEmpty() ? CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState()
                : ChipTests.facing(block, facings.get(random.nextInt(facings.size())));
        }

        private boolean otherOutput(int cell, Direction side) {
            return IntStream.range(0, cell).anyMatch(other -> states[other] != null && beside(other, side) < 0 && hasOutput(states[other], side));
        }

        private int beside(int cell, Direction side) {
            int x = cell % width + side.getStepX();
            int z = cell / width + side.getStepZ();
            return x < 0 || z < 0 || x >= width || z >= depth ? -1 : z * width + x;
        }

        private static boolean isCircuit(@Nullable BlockState state) {
            return state != null && !(state.getBlock() instanceof AbstractWireBlock);
        }

        private static boolean hasOutput(BlockState state, Direction side) {
            return isCircuit(state) && !(state.getBlock() instanceof NumberDisplayBlock)
                && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == side.getOpposite();
        }

        /** Circuits that touch without a wire or a wait could switch forever in one tick. */
        private void breakLoops() {
            for (int i = 0; i < states.length; i++) {
                if (isCircuit(states[i]) && reaches(i, i, new boolean[states.length])) states[i] = CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState();
            }
        }

        private boolean reaches(int from, int target, boolean[] seen) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int next = beside(from, side);
                if (next < 0 || !isCircuit(states[next]) || !mayRead(states[next], side.getOpposite())) continue;
                Block block = states[next].getBlock();
                if (block == CircuitsBlocks.CLOCK.get() || block == CircuitsBlocks.DELAY.get()) continue;
                if (next == target) return true;
                if (seen[next]) continue;
                seen[next] = true;
                if (reaches(next, target, seen)) return true;
            }
            return false;
        }

        private static boolean mayRead(BlockState state, Direction side) {
            return !hasOutput(state, side);
        }

        BlockPos pos(int cell) {
            return origin.offset(cell % width, 0, cell / width);
        }

        private void set(BlockPos pos, BlockState state) {
            level.setBlockAndUpdate(pos, state);
        }

        private void placeCell(int cell) {
            set(pos(cell), states[cell]);
            BlockEntity be = level.getBlockEntity(pos(cell));
            if (be instanceof ClockBE clock) {
                // Clicking it would also restart the period
                ObfuscationReflectionHelper.setPrivateValue(ClockBE.class, clock, ClockBE.PERIODS.get(steps[cell] % 3), "period");
            } else if (be instanceof Adjustable adjustable) {
                for (int i = 0; i < (be instanceof DelayBE ? 4 + steps[cell] : 3 * steps[cell]); i++) adjustable.step(1);
            }
        }

        private void placeSurroundings(int side, BlockPos pos) {
            if (ports[side] < 0) return;
            if (sources[side]) {
                set(pos, Blocks.TARGET.defaultBlockState());
                set(pos, Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strengths[side]));
            } else {
                set(pos, Blocks.REDSTONE_LAMP.defaultBlockState());
            }
        }

        private BlockPos besideCircuit(int side) {
            return pos(ports[side]).relative(Direction.from2DDataValue(side));
        }

        private Direction chipSide(int side) {
            return Direction.from2DDataValue(side - Direction.NORTH.get2DDataValue() + chipFacing.get2DDataValue() + 4);
        }

        private BlockPos besideChip(int side) {
            return chip.relative(chipSide(side));
        }

        boolean pack() {
            for (int i = 0; i < 4; i++) if (ports[i] >= 0) placeSurroundings(i, besideCircuit(i));
            for (int i = 0; i < states.length; i++) if (states[i] != null) placeCell(i);
            ChipPacking.Result result = ChipPacking.pack(level, pos(0), pos(states.length - 1), Direction.NORTH);
            design = result.design();
            if (design == null) trace.add(ChipTests.error(result));
            for (int i = 0; i < states.length; i++) {
                if (states[i] != null && (design == null || remembers(level.getBlockEntity(pos(i))))) set(pos(i), Blocks.AIR.defaultBlockState());
            }
            if (design == null) {
                skipped = true;
                return false;
            }
            chipFacing = Direction.from2DDataValue(random.nextInt(4));
            for (int i = 0; i < 4; i++) if (ports[i] >= 0) placeSurroundings(i, besideChip(i));
            for (int i = 0; i < states.length; i++) {
                if (states[i] == null || level.getBlockState(pos(i)).isAir()) continue;
                set(pos(i), Blocks.AIR.defaultBlockState());
            }
            for (int i = 0; i < states.length; i++) {
                if (states[i] != null && !isRemembering(i)) placeCell(i);
            }
            return true;
        }

        private boolean isRemembering(int cell) {
            return ChipParityGameTests.remembers(states[cell].getBlock());
        }

        void watchSettling() {
            List<Integer> now = IntStream.range(0, states.length).map(i -> output(i)).boxed().toList();
            quietFor = now.equals(lastOutputs) ? quietFor + 1 : 0;
            lastOutputs = now;
        }

        private int output(int cell) {
            BlockState state = level.getBlockState(pos(cell));
            if (state.getBlock() instanceof AbstractWireBlock) {
                return 16 * level.getSignal(pos(cell), Direction.NORTH) + level.getSignal(pos(cell), Direction.EAST);
            }
            return state.getBlock() instanceof CircuitBlock ? state.getAnalogOutputSignal(level, pos(cell)) : 0;
        }

        void start() {
            if (quietFor < QUIET_TICKS) {
                trace.add("unsettled");
                skipped = true;
                return;
            }
            for (int i = 0; i < states.length; i++) {
                if (states[i] != null && isRemembering(i)) placeCell(i);
            }
            ChipTests.place(level, chip, ChipTests.withDesign(design), chipFacing);
        }

        private List<Integer> outputs(boolean ofChip) {
            List<Integer> outputs = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                Direction side = Direction.from2DDataValue(i);
                if (!design.hasPort(side) || !design.isOutput(side)) continue;
                if (ofChip) {
                    outputs.add(level.getSignal(chip, chipSide(i).getOpposite()));
                } else {
                    outputs.add(level.getSignal(pos(outputCell(side)), side.getOpposite()));
                }
            }
            return outputs;
        }

        private int outputCell(Direction side) {
            if (ports[side.get2DDataValue()] >= 0) {
                int port = ports[side.get2DDataValue()];
                if (states[port] != null && (!isCircuit(states[port]) || hasOutput(states[port], side))) return port;
            }
            return IntStream.range(0, states.length).filter(cell -> states[cell] != null && beside(cell, side) < 0 && hasOutput(states[cell], side))
                .findFirst().orElseThrow();
        }

        void compare(GameTestHelper helper, int tick) {
            List<Integer> real = outputs(false);
            List<Integer> packed = outputs(true);
            trace.add(tick + ": " + real + " " + packed + cells());
            if (!real.equals(packed)) {
                LOGGER.error("{}{}", name, describe());
                helper.fail(name + " differs from its chip in tick " + tick + ": " + real + ", but the chip gives " + packed);
            }
            if (tick > 0 && !real.equals(lastOutputs)) outputsChanged = true;
            lastOutputs = real;
        }

        void changeInputs() {
            for (int i = 0; i < 4; i++) {
                if (ports[i] < 0 || !sources[i] || random.nextInt(6) != 0) continue;
                strengths[i] = randomStrength();
                trace.add("in " + i + " = " + strengths[i]);
                BlockState source = Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strengths[i]);
                set(besideCircuit(i), source);
                set(besideChip(i), source);
            }
        }

        private String cells() {
            StringBuilder text = new StringBuilder(" ");
            for (int i = 0; i < states.length; i++) if (states[i] != null) text.append(output(i)).append(' ');
            text.append("|");
            ((ChipBE) level.getBlockEntity(chip)).saveWithoutMetadata(level.registryAccess()).getCompound("State").getList("Cells", Tag.TAG_INT_ARRAY)
                .forEach(cell -> text.append(((IntArrayTag) cell).getAsIntArray()[0]).append(' '));
            return text.toString();
        }

        private String describe() {
            StringBuilder text = new StringBuilder("\nfacing " + chipFacing + ", ports " + design.ports());
            for (int i = 0; i < states.length; i++) {
                if (i % width == 0) text.append('\n');
                text.append(states[i] == null ? "-" : level.getBlockState(pos(i)).getBlock().getDescriptionId().replaceAll(".*\\.", "")
                    + (isCircuit(states[i]) ? ">" + states[i].getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite().getName().charAt(0) : "")
                    + "=" + output(i) + (level.getBlockEntity(pos(i)) instanceof Adjustable a ? "(" + a.describeSetting().getString() + ")" : "")).append("  ");
            }
            text.append('\n').append(((ChipBE) level.getBlockEntity(chip)).saveWithoutMetadata(level.registryAccess()).get("State"));
            for (String line : trace.subList(Math.max(0, trace.size() - 30), trace.size())) text.append("\n  ").append(line);
            return text.toString();
        }

        void clear(int maxSize) {
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(maxSize + 5, 0, maxSize))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void compare(GameTestHelper helper, int offset, int pairs, int maxSize, int enough, Predicate<Block> allowed) {
        ReloadedChunk chunk = new ReloadedChunk(helper, offset);
        List<Pair> all = new ArrayList<>();
        int[] tick = {0};
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                for (int i = 0; i < pairs; i++) {
                    Pair pair = new Pair(helper.getLevel(), offset * 1000L + i, chunk.pos(1, 1).above(2 * i), maxSize, allowed);
                    pair.pack();
                    all.add(pair);
                }
            })
            .thenExecuteFor(SETTLE_TICKS, () -> running(all).forEach(Pair::watchSettling))
            .thenExecute(() -> {
                running(all).forEach(Pair::start);
                running(all).forEach(pair -> pair.compare(helper, 0));
            })
            .thenExecuteFor(TICKS, () -> {
                tick[0]++;
                for (Pair pair : running(all)) {
                    pair.compare(helper, tick[0]);
                    pair.changeInputs();
                }
            })
            .thenExecute(() -> {
                int compared = running(all).size();
                long active = running(all).stream().filter(pair -> pair.outputsChanged).count();
                LOGGER.info("CHIP PARITY: compared {} of {} circuits, {} with changing outputs; skipped: {}", compared, pairs, active,
                    all.stream().filter(pair -> pair.skipped).map(pair -> pair.trace.getLast()).toList());
                helper.assertTrue(compared >= enough, "only " + compared + " circuits were compared");
                helper.assertTrue(active >= enough / 5, "only " + active + " circuits changed their outputs");
                all.forEach(pair -> pair.clear(maxSize));
            })
            .thenSucceed();
    }

    private static List<Pair> running(List<Pair> pairs) {
        return pairs.stream().filter(pair -> !pair.skipped).toList();
    }

    @GameTest(template = "platform", batch = BATCH, timeoutTicks = 50000)
    public static void singleCircuitsAndSmallOnes(GameTestHelper helper) {
        compare(helper, 1420, 105, 2, 80, block -> true);
    }

    @GameTest(template = "platform", batch = BATCH, timeoutTicks = 50000)
    public static void circuitsWithoutMemory(GameTestHelper helper) {
        compare(helper, 1480, 105, 5, 80, block -> !remembers(block));
    }

    @GameTest(template = "platform", batch = BATCH, timeoutTicks = 50000)
    public static void circuitsWithEverything(GameTestHelper helper) {
        compare(helper, 1540, 105, 5, 80, block -> true);
    }

    @GameTest(template = "platform", batch = BATCH, timeoutTicks = 50000)
    public static void circuitsWithTimers(GameTestHelper helper) {
        compare(helper, 1600, 105, 4, 80, ChipParityGameTests::remembers);
    }

    private static boolean remembers(Block block) {
        return block instanceof EntityBlock entity && remembers(entity.newBlockEntity(BlockPos.ZERO, block.defaultBlockState()));
    }
}
