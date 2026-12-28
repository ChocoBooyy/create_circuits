package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.IntSupplier;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class LoopGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;
    /** Counts block updates, so nothing else should run beside it. */
    public static final String BATCH = "loops";

    private static final int TICKS = 40;

    private static final class Watch {

        private final UpdateCounter updates;
        private final IntSupplier signal;
        private int last = -1;
        private int switches;

        Watch(GameTestHelper helper, IntSupplier signal) {
            this(UpdateCounter.around(helper), signal);
        }

        Watch(UpdateCounter updates, IntSupplier signal) {
            this.updates = updates;
            this.signal = signal;
        }

        void tick() {
            updates.assertFew();
            int now = signal.getAsInt();
            if (last >= 0 && now != last) switches++;
            last = now;
        }

        void assertSwitched(GameTestHelper helper) {
            helper.assertTrue(switches >= TICKS / 2, "only switched " + switches + " times in " + TICKS + " ticks");
        }
    }

    private static int output(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        return helper.getBlockState(pos).getAnalogOutputSignal(level, helper.absolutePos(pos));
    }

    private static void placeDust(GameTestHelper helper, BlockPos... path) {
        for (BlockPos pos : path) {
            helper.setBlock(pos.below(), Blocks.SMOOTH_STONE);
            helper.setBlock(pos, Blocks.REDSTONE_WIRE);
        }
    }

    private static BlockState facingNorth(Block block) {
        return ChipTests.facing(block, Direction.NORTH);
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void notGateInADustLoop(GameTestHelper helper) {
        ChipTests.clear(helper);
        Watch watch = new Watch(helper, () -> output(helper, CENTER));
        helper.setBlock(CENTER, facingNorth(CircuitsBlocks.NOT_GATE.get()));
        placeDust(helper, CENTER.south(), CENTER.south().east(), CENTER.south().east(2), CENTER.east(2),
            CENTER.north().east(2), CENTER.north().east(), CENTER.north());
        helper.startSequence()
            .thenExecuteFor(TICKS, watch::tick)
            .thenExecute(() -> watch.assertSwitched(helper))
            .thenExecute(() -> helper.setBlock(CENTER.south().east(2), Blocks.AIR))
            .thenIdle(12)
            .thenExecute(() -> {
                for (int i = 0; i < 5; i++) {
                    helper.setBlock(CENTER.north().west(), Blocks.REDSTONE_BLOCK);
                    helper.assertValueEqual(output(helper, CENTER), 0, "output with the input on");
                    helper.setBlock(CENTER.north().west(), Blocks.AIR);
                    helper.assertValueEqual(output(helper, CENTER), 15, "output with the input off");
                }
            })
            .thenExecute(() -> ChipTests.clear(helper))
            .thenSucceed();
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void gatesNextToEachOther(GameTestHelper helper) {
        ChipTests.clear(helper);
        Watch watch = new Watch(helper, () -> output(helper, CENTER));
        // Facing north, the left input is in the east
        helper.setBlock(CENTER, facingNorth(CircuitsBlocks.XOR_GATE.get()));
        helper.setBlock(CENTER.west(), facingNorth(CircuitsBlocks.OR_GATE.get()));
        helper.assertValueEqual(output(helper, CENTER), 0, "output before the start");
        helper.setBlock(CENTER.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
            .thenExecuteFor(TICKS, watch::tick)
            .thenExecute(() -> watch.assertSwitched(helper))
            .thenExecute(() -> helper.setBlock(CENTER.west(), Blocks.AIR))
            .thenIdle(12)
            .thenExecute(() -> helper.assertValueEqual(output(helper, CENTER), 15, "output without the other gate"))
            .thenExecute(() -> helper.setBlock(CENTER.east(), Blocks.AIR))
            .thenExecute(() -> helper.assertValueEqual(output(helper, CENTER), 0, "output with the source off"))
            .thenExecute(() -> ChipTests.clear(helper))
            .thenSucceed();
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void selectorInADustLoop(GameTestHelper helper) {
        ChipTests.clear(helper);
        Watch watch = new Watch(helper, () -> output(helper, CENTER));
        helper.setBlock(CENTER, facingNorth(CircuitsBlocks.SELECTOR.get()));
        placeDust(helper, CENTER.south(), CENTER.south().west(), CENTER.south().west(2), CENTER.west(2),
            CENTER.north().west(2), CENTER.north().west(), CENTER.north());
        helper.setBlock(CENTER.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
            .thenExecuteFor(TICKS, watch::tick)
            .thenExecute(() -> watch.assertSwitched(helper))
            .thenExecute(() -> ChipTests.clear(helper))
            .thenSucceed();
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void chipInADustLoop(GameTestHelper helper) {
        ItemStack chip = ChipTests.nand(helper);
        ChipTests.place(helper, chip, Direction.NORTH);
        IntSupplier output = () -> helper.getLevel().getSignal(helper.absolutePos(CENTER), Direction.NORTH);
        Watch watch = new Watch(helper, output);
        placeDust(helper, CENTER.south(), CENTER.south().east(), CENTER.east());
        helper.setBlock(CENTER.west(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
            .thenExecuteFor(TICKS, watch::tick)
            .thenExecute(() -> watch.assertSwitched(helper))
            .thenExecute(() -> helper.setBlock(CENTER.west(), Blocks.AIR))
            .thenIdle(12)
            .thenExecute(() -> helper.assertValueEqual(output.getAsInt(), 15, "output with one input off"))
            .thenExecute(() -> ChipTests.clear(helper))
            .thenSucceed();
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void loopInsideAChip(GameTestHelper helper) {
        ChipTests.clear(helper);
        BlockPos xor = new BlockPos(2, 1, 1);
        helper.setBlock(xor, facingNorth(CircuitsBlocks.XOR_GATE.get()));
        helper.setBlock(xor.west(), facingNorth(CircuitsBlocks.OR_GATE.get()));
        helper.setBlock(xor.south(), CircuitsBlocks.CIRCUIT_WIRE.get());
        helper.setBlock(xor.east(), Blocks.TARGET);
        helper.setBlock(xor.south(2), Blocks.REDSTONE_LAMP);
        ItemStack chip = ChipTests.packed(helper, xor.west(), xor.south());
        ChipTests.place(helper, chip, Direction.NORTH);
        IntSupplier output = () -> helper.getLevel().getSignal(helper.absolutePos(CENTER), Direction.NORTH);
        Watch watch = new Watch(helper, output);
        helper.setBlock(CENTER.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
            .thenExecuteFor(TICKS, watch::tick)
            .thenExecute(() -> watch.assertSwitched(helper))
            .thenExecute(() -> ChipTests.clear(helper))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void loopSurvivesReloading(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 1780);
        BlockPos xor = chunk.pos(8, 8);
        UpdateCounter updates = UpdateCounter.around(helper, xor);
        Watch before = new Watch(updates, () -> chunk.output(xor));
        Watch after = new Watch(updates, () -> chunk.output(xor));
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                chunk.set(xor, facingNorth(CircuitsBlocks.XOR_GATE.get()));
                chunk.set(xor.west(), facingNorth(CircuitsBlocks.OR_GATE.get()));
                chunk.set(xor.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            })
            .thenExecuteFor(TICKS, before::tick)
            .thenExecute(() -> before.assertSwitched(helper))
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenIdle(2)
            .thenExecuteFor(TICKS, after::tick)
            .thenExecute(() -> after.assertSwitched(helper))
            .thenExecute(() -> chunk.clear(xor.east(), xor, xor.west()))
            .thenSucceed();
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void outputThroughASolidBlock(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (Block gate : List.of(CircuitsBlocks.NOT_GATE.get(), CircuitsBlocks.OR_GATE.get(), CircuitsBlocks.ADDER.get())) {
                ChipTests.clear(helper);
                CircuitBench bench = CircuitBench.place(helper, gate, facing);
                boolean inverted = gate == CircuitsBlocks.NOT_GATE.get();
                Direction input = inverted ? facing : bench.left();
                BlockPos dust = CENTER.relative(bench.outputSide(), 2);
                helper.setBlock(CENTER.relative(bench.outputSide()), Blocks.STONE);
                placeDust(helper, dust);
                String name = gate.getDescriptionId() + " facing " + facing;
                for (int i = 0; i < 3; i++) {
                    helper.setBlock(CENTER.relative(input), Blocks.REDSTONE_BLOCK);
                    helper.assertValueEqual(power(helper, dust), inverted ? 0 : 15, name + ", input on");
                    helper.setBlock(CENTER.relative(input), Blocks.AIR);
                    helper.assertValueEqual(power(helper, dust), inverted ? 15 : 0, name + ", input off");
                }
                if (!inverted) helper.setBlock(CENTER.relative(input), Blocks.REDSTONE_BLOCK);
                helper.assertValueEqual(power(helper, dust), 15, name + ", before it is removed");
                helper.setBlock(CENTER, Blocks.AIR);
                helper.assertValueEqual(power(helper, dust), 0, name + ", after it was removed");
            }
        }
        ChipTests.clear(helper);
        CircuitBench latch = CircuitBench.place(helper, CircuitsBlocks.SR_LATCH.get(), Direction.NORTH);
        BlockPos dust = CENTER.south(2);
        helper.setBlock(CENTER.south(), Blocks.STONE);
        placeDust(helper, dust);
        helper.startSequence()
            .thenExecute(() -> latch.power(latch.left(), 15))
            .thenIdle(3)
            .thenExecute(() -> helper.assertValueEqual(power(helper, dust), 15, "latch set"))
            .thenExecute(() -> latch.power(latch.left(), 0))
            .thenExecute(() -> latch.power(latch.right(), 15))
            .thenIdle(3)
            .thenExecute(() -> helper.assertValueEqual(power(helper, dust), 0, "latch reset"))
            .thenSucceed();
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void pistonBehindASolidBlock(GameTestHelper helper) {
        ChipTests.clear(helper);
        helper.setBlock(CENTER.north(), facingNorth(CircuitsBlocks.NOT_GATE.get()));
        checkPistonBehindASolidBlock(helper);
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void pistonBehindASolidBlockAtAChip(GameTestHelper helper) {
        ItemStack chip = ChipTests.single(helper, CircuitsBlocks.NOT_GATE.get());
        ChipTests.clear(helper);
        ChipTests.place(helper.getLevel(), helper.absolutePos(CENTER.north()), chip, Direction.NORTH);
        checkPistonBehindASolidBlock(helper);
    }

    private static void checkPistonBehindASolidBlock(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.STONE);
        BlockPos piston = CENTER.south();
        helper.setBlock(piston, Blocks.STICKY_PISTON.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
        BlockPos input = CENTER.north(2);
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.assertBlockProperty(piston, BlockStateProperties.EXTENDED, true))
            .thenExecute(() -> helper.setBlock(input, Blocks.REDSTONE_BLOCK))
            .thenIdle(4)
            .thenExecute(() -> helper.assertBlockProperty(piston, BlockStateProperties.EXTENDED, false))
            .thenExecute(() -> helper.setBlock(input, Blocks.AIR))
            .thenIdle(4)
            .thenExecute(() -> helper.assertBlockProperty(piston, BlockStateProperties.EXTENDED, true))
            .thenSucceed();
    }

    private static int power(GameTestHelper helper, BlockPos dust) {
        return helper.getBlockState(dust).getValue(BlockStateProperties.POWER);
    }
}
