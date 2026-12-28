package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClockGameTests {

    private static CircuitBench place(GameTestHelper helper, Direction facing) {
        return CircuitBench.place(helper, CircuitsBlocks.CLOCK.get(), facing);
    }

    private static ClockBE clock(GameTestHelper helper) {
        return helper.getBlockEntity(CircuitBench.CENTER);
    }

    @GameTest(template = "platform")
    public static void clockSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.CLOCK, "clock", Set.of("facing", "active", "input_a"), Set.of("Output", "Period"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void clockSetting(GameTestHelper helper) {
        place(helper, Direction.NORTH);
        DeviceTests.checkSetting(helper, List.of(4, 10, 20, 40, 100, 200), 20, () -> clock(helper).getPeriod());
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 1500)
    public static void clockTiming(GameTestHelper helper) {
        CircuitBench bench = place(helper, Direction.NORTH);
        List<Long> switches = new ArrayList<>();
        int[] last = {0};
        int[] measured = {0};
        helper.onEachTick(() -> {
            if (measured[0] == ClockBE.PERIODS.size()) return;
            int output = bench.signalTo(bench.outputSide());
            if (output == last[0]) return;
            bench.assertOutput(output, "a switch");
            helper.assertValueEqual(output, 15 - last[0], "strength of the pulse");
            last[0] = output;
            switches.add(helper.getTick());
            if (switches.size() < 5) return;
            int period = clock(helper).getPeriod();
            for (int i = 1; i < 5; i++) {
                helper.assertValueEqual(switches.get(i) - switches.get(i - 1), period / 2L, "half of period " + period);
            }
            switches.clear();
            if (++measured[0] == ClockBE.PERIODS.size()) {
                helper.succeed();
            } else {
                DeviceTests.click(helper, false);
            }
        });
    }

    @GameTest(template = "platform", timeoutTicks = 400)
    public static void clockPauses(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.CLOCK.get(), facing);
            sequence
                .thenExecute(() -> place(helper, facing))
                .thenIdle(3)
                .thenExecute(() -> {
                    bench.assertOutput(15, "no input");
                    for (Direction ignored : List.of(bench.left(), bench.right(), bench.outputSide())) {
                        bench.power(ignored, 15);
                        bench.assertOutput(15, "a signal only on " + ignored);
                    }
                    bench.power(facing, 1);
                    bench.assertOutput(0, "a powered input");
                })
                .thenExecuteFor(25, () -> bench.assertOutput(0, "a powered input"))
                .thenExecute(() -> {
                    bench.power(facing, 0);
                    bench.power(facing, 1);
                    bench.power(facing, 0);
                })
                .thenIdle(3)
                .thenExecute(() -> bench.assertOutput(15, "the input released"))
                .thenIdle(10)
                .thenExecute(() -> bench.assertOutput(0, "half a period later"));
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void clockPausedByItself(GameTestHelper helper) {
        place(helper, Direction.NORTH);
        for (BlockPos pos : List.of(new BlockPos(2, 1, 3), new BlockPos(3, 1, 3), new BlockPos(3, 1, 2),
                new BlockPos(3, 1, 1), new BlockPos(2, 1, 1))) {
            helper.setBlock(pos.below(), Blocks.STONE);
            helper.setBlock(pos, Blocks.REDSTONE_WIRE);
        }
        helper.startSequence()
            .thenIdle(40)
            .thenExecute(() -> {
                for (int x = 1; x <= 3; x++) helper.setBlock(new BlockPos(x, 1, 1), Blocks.AIR);
                helper.setBlock(new BlockPos(3, 1, 2), Blocks.AIR);
            })
            .thenIdle(3)
            .thenExecute(() -> helper.assertValueEqual(clock(helper).getOutput(), 15, "output after opening the loop"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void clockSurvivesReloading(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 220);
        BlockPos pos = chunk.pos(8, 8);
        List<Long> switches = new ArrayList<>();
        int[] last = {0};
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                chunk.set(pos, CircuitsBlocks.CLOCK.get().defaultBlockState());
                ((ClockBE) chunk.blockEntity(pos)).step(1);
            })
            .thenIdle(23)
            .thenExecute(() -> helper.assertValueEqual(chunk.output(pos), 15, "output before unloading"))
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                helper.assertValueEqual(((ClockBE) chunk.blockEntity(pos)).getPeriod(), 40, "period after loading");
                last[0] = chunk.output(pos);
            })
            .thenExecuteFor(70, () -> {
                if (chunk.output(pos) != last[0]) {
                    last[0] = chunk.output(pos);
                    switches.add(helper.getTick());
                }
            })
            .thenExecute(() -> {
                helper.assertTrue(switches.size() >= 3, "only " + switches.size() + " switches after loading");
                helper.assertValueEqual(switches.get(1) - switches.get(0), 20L, "first half period after loading");
                helper.assertValueEqual(switches.get(2) - switches.get(1), 20L, "second half period after loading");
                chunk.clear(pos);
            })
            .thenSucceed();
    }
}
