package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class PulseGameTests {

    @GameTest(template = "platform")
    public static void pulseSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.PULSE, "pulse", Set.of("facing", "active", "input_a"), Set.of("Output", "WasOn"));
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 300)
    public static void pulseLastsTwoTicks(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.PULSE.get(), facing);
            sequence
                .thenExecute(() -> {
                    CircuitBench.place(helper, CircuitsBlocks.PULSE.get(), facing);
                    for (Direction ignored : new Direction[] {bench.left(), bench.right(), bench.outputSide()}) {
                        bench.power(ignored, 15);
                        bench.assertOutput(0, "a signal only on " + ignored);
                    }
                    bench.power(facing, 1);
                    bench.assertOutput(15, "the input just turned on");
                })
                .thenIdle(1)
                .thenExecute(() -> bench.assertOutput(15, "1 tick later"))
                .thenIdle(1)
                .thenExecute(() -> bench.assertOutput(0, "2 ticks later"))
                .thenExecuteFor(10, () -> bench.assertOutput(0, "the input still on"))
                .thenExecute(() -> {
                    bench.power(facing, 15);
                    bench.assertOutput(0, "a stronger input");
                    bench.power(facing, 0);
                    bench.assertOutput(0, "the input turned off");
                    bench.power(facing, 15);
                    bench.power(facing, 0);
                    bench.assertOutput(15, "an input that is already over");
                })
                .thenIdle(1)
                .thenExecute(() -> bench.assertOutput(15, "1 tick after a short input"))
                .thenIdle(1)
                .thenExecute(() -> bench.assertOutput(0, "2 ticks after a short input"));
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50)
    public static void pulsePlacedAgain(GameTestHelper helper) {
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.PULSE.get(), Direction.NORTH);
        helper.startSequence()
            .thenExecute(() -> bench.power(Direction.NORTH, 15))
            .thenIdle(1)
            .thenExecute(() -> {
                helper.setBlock(CircuitBench.CENTER, Blocks.AIR);
                helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.PULSE.get());
                bench.assertOutput(0, "a signal from before it was placed");
                bench.power(Direction.NORTH, 0);
                bench.power(Direction.NORTH, 15);
                bench.assertOutput(15, "a new signal");
            })
            .thenIdle(1)
            .thenExecute(() -> bench.assertOutput(15, "1 tick after the new signal"))
            .thenIdle(1)
            .thenExecute(() -> bench.assertOutput(0, "2 ticks after the new signal"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void pulseSurvivesReloading(GameTestHelper helper) {
        DeviceTests.checkReload(helper, 1180, CircuitsBlocks.PULSE.get().defaultBlockState(),
            (chunk, pos) -> {
                chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.assertValueEqual(chunk.output(pos), 15, "output before unloading");
            },
            (chunk, pos) -> {
                chunk.set(pos.above(), Blocks.STONE.defaultBlockState());
                chunk.clear(pos.above());
                helper.assertValueEqual(chunk.output(pos), 0, "output after loading, with the input still on");
                chunk.clear(pos.north());
                chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.assertValueEqual(chunk.output(pos), 15, "output after a new signal");
            });
    }
}
