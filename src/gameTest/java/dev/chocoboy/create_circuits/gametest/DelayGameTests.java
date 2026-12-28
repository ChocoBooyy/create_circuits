package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class DelayGameTests {

    private static CircuitBench place(GameTestHelper helper, Direction facing) {
        return CircuitBench.place(helper, CircuitsBlocks.DELAY.get(), facing);
    }

    private static DelayBE delay(GameTestHelper helper) {
        return helper.getBlockEntity(CircuitBench.CENTER);
    }

    @GameTest(template = "platform")
    public static void delaySavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.DELAY, "delay", Set.of("facing", "active", "input_a"), Set.of("Output", "Delay", "Pending"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void delaySetting(GameTestHelper helper) {
        place(helper, Direction.NORTH);
        DeviceTests.checkSetting(helper, List.of(2, 4, 10, 20, 40, 100, 200), 20, () -> delay(helper).getDelay());
        helper.succeed();
    }

    private static final int[] SIGNAL = {7, 0, 0, 15, 3, 3, 3, 0, 1, 2, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 4, 0};

    private static int signalAt(int tick) {
        return tick >= 0 && tick < SIGNAL.length ? SIGNAL[tick] : 0;
    }

    @GameTest(template = "platform", timeoutTicks = 1000)
    public static void delayRepeatsItsInput(GameTestHelper helper) {
        Direction[] facings = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        CircuitBench[] bench = new CircuitBench[1];
        int[] index = {0};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (index[0] == DelayBE.DELAYS.size()) return;
            int delay = DelayBE.DELAYS.get(index[0]);
            if (tick[0] == 0) {
                bench[0] = place(helper, facings[index[0] % 4]);
                while (delay(helper).getDelay() != delay) delay(helper).step(1);
            }
            bench[0].power(bench[0].facing(), signalAt(tick[0]));
            bench[0].assertOutput(signalAt(tick[0] - delay), "delay " + delay + " at tick " + tick[0]);
            if (++tick[0] > delay + SIGNAL.length) {
                tick[0] = 0;
                if (++index[0] == DelayBE.DELAYS.size()) helper.succeed();
            }
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void delayIgnoresOtherSidesAndFlicker(GameTestHelper helper) {
        CircuitBench bench = place(helper, Direction.NORTH);
        for (Direction ignored : List.of(bench.left(), bench.right(), bench.outputSide())) bench.power(ignored, 15);
        bench.power(Direction.NORTH, 5);
        bench.power(Direction.NORTH, 0);
        helper.startSequence()
            .thenExecuteFor(25, () -> bench.assertOutput(0, "signals that do not count"))
            .thenExecute(() -> {
                bench.power(Direction.NORTH, 5);
                bench.power(Direction.NORTH, 0);
                bench.power(Direction.NORTH, 9);
            })
            .thenIdle(19)
            .thenExecute(() -> bench.assertOutput(0, "9 on its way"))
            .thenIdle(1)
            .thenExecute(() -> bench.assertOutput(9, "9 arrived"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 300)
    public static void delayStartsOver(GameTestHelper helper) {
        CircuitBench bench = place(helper, Direction.NORTH);
        helper.startSequence()
            .thenExecute(() -> bench.power(Direction.NORTH, 8))
            .thenIdle(15)
            .thenExecute(() -> DeviceTests.click(helper, true))
            .thenIdle(9)
            .thenExecute(() -> bench.assertOutput(0, "9 ticks after choosing 10"))
            .thenIdle(1)
            .thenExecute(() -> bench.assertOutput(8, "10 ticks after choosing 10"))
            .thenExecute(() -> bench.power(Direction.NORTH, 3))
            .thenIdle(5)
            .thenExecute(() -> {
                helper.setBlock(CircuitBench.CENTER, Blocks.AIR);
                helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.DELAY.get());
            })
            .thenIdle(19)
            .thenExecute(() -> bench.assertOutput(0, "19 ticks after placing it again"))
            .thenIdle(1)
            .thenExecute(() -> bench.assertOutput(3, "20 ticks after placing it again"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void delaySurvivesReloading(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 1120);
        BlockPos pos = chunk.pos(8, 8);
        long[] sent = new long[2];
        long[] arrived = new long[2];
        long[] loaded = new long[1];
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                chunk.set(pos, CircuitsBlocks.DELAY.get().defaultBlockState());
                DelayBE delay = (DelayBE) chunk.blockEntity(pos);
                while (delay.getDelay() != 200) delay.step(1);
                chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                sent[0] = helper.getTick();
            })
            .thenIdle(7)
            .thenExecute(() -> {
                chunk.clear(pos.north());
                sent[1] = helper.getTick();
                helper.assertValueEqual(chunk.output(pos), 0, "output before unloading");
            })
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenIdle(220)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                loaded[0] = helper.getTick();
                helper.assertValueEqual(((DelayBE) chunk.blockEntity(pos)).getDelay(), 200, "delay after loading");
                helper.assertValueEqual(chunk.output(pos), 0, "output right after loading");
            })
            .thenExecuteFor(210, () -> {
                int output = chunk.output(pos);
                if (output > 0 && arrived[0] == 0) arrived[0] = helper.getTick();
                if (output == 0 && arrived[0] > 0 && arrived[1] == 0) arrived[1] = helper.getTick();
            })
            .thenExecute(() -> {
                helper.assertTrue(arrived[0] > loaded[0] + 20, "the signal did not wait for its chunk");
                helper.assertValueEqual(arrived[1] - arrived[0], sent[1] - sent[0], "length of the signal after loading");
                chunk.clear(pos);
            })
            .thenSucceed();
    }

    private static void checkClockIntoDelay(GameTestHelper helper, int period, int delay) {
        BlockPos clock = new BlockPos(1, 1, 1);
        BlockPos chip = new BlockPos(3, 1, 1);
        List<Integer> in = new ArrayList<>();
        List<Integer> out = new ArrayList<>();
        ChipTests.clear(helper);
        placeWithSetting(helper, clock, CircuitsBlocks.CLOCK.get(), "Period: " + period + " ticks");
        placeWithSetting(helper, clock.south(), CircuitsBlocks.DELAY.get(), "Delay: " + delay + " ticks");
        ItemStack packed = ChipTests.packed(helper, clock, clock.south());
        ChipTests.place(helper.getLevel(), helper.absolutePos(chip), packed, Direction.NORTH);
        helper.startSequence()
            .thenExecuteFor(4 * period, () -> {
                in.add(output(helper, clock));
                out.add(output(helper, clock.south()));
                if (out.size() > delay) {
                    helper.assertValueEqual(out.getLast(), in.get(out.size() - 1 - delay), "delayed output in tick " + out.size());
                }
            })
            .thenExecute(() -> helper.assertTrue(out.contains(15) && in.contains(0), "the clock did not switch"))
            // A clock in a chip starts on its own, so only compare lengths
            .thenExecute(() -> {
                in.clear();
                out.clear();
            })
            .thenExecuteFor(4 * period, () -> out.add(helper.getLevel().getSignal(helper.absolutePos(chip), Direction.NORTH)))
            .thenExecute(() -> {
                int changes = 0;
                int last = -1;
                for (int i = 1; i < out.size(); i++) {
                    if (out.get(i).equals(out.get(i - 1))) continue;
                    changes++;
                    if (last >= 0) helper.assertValueEqual(i - last, period / 2, "ticks between two changes in the chip");
                    last = i;
                }
                helper.assertTrue(changes >= 7, "the chip changed only " + changes + " times: " + out);
            })
            .thenSucceed();
    }

    private static void placeWithSetting(GameTestHelper helper, BlockPos pos, Block circuit, String setting) {
        helper.setBlock(pos, ChipTests.facing(circuit, Direction.NORTH));
        Adjustable adjustable = (Adjustable) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        for (int i = 0; i < 10 && !adjustable.describeSetting().getString().equals(setting); i++) adjustable.step(1);
        helper.assertValueEqual(adjustable.describeSetting().getString(), setting, "setting");
    }

    private static int output(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(pos));
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void clockOf20IntoDelayOf10(GameTestHelper helper) {
        checkClockIntoDelay(helper, 20, 10);
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void clockOf4IntoDelayOf2(GameTestHelper helper) {
        checkClockIntoDelay(helper, 4, 2);
    }
}
