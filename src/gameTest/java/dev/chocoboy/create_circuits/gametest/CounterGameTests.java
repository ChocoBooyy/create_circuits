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
public class CounterGameTests {

    @GameTest(template = "platform")
    public static void counterSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.COUNTER, "counter", Set.of("facing", "active", "input_a", "input_b"), Set.of("Output", "WasOn"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void counterCountsWrapsAndResets(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.COUNTER.get(), facing);
            bench.assertOutput(0, "nothing counted");
            for (int pulse = 1; pulse <= 34; pulse++) {
                bench.power(bench.left(), pulse % 15 + 1);
                bench.assertOutput(pulse % 16, "pulse " + pulse);
                bench.power(bench.left(), 15 - pulse % 15);
                helper.setBlock(CircuitBench.CENTER.above(), pulse % 2 == 0 ? Blocks.STONE : Blocks.AIR);
                bench.assertOutput(pulse % 16, "pulse " + pulse + " still on");
                bench.power(bench.left(), 0);
                bench.assertOutput(pulse % 16, "pulse " + pulse + " over");
            }
            for (Direction ignored : new Direction[] {facing, bench.outputSide()}) {
                bench.power(ignored, 15);
                bench.assertOutput(2, "a signal only on " + ignored);
                bench.power(ignored, 0);
            }
            bench.power(bench.right(), 1);
            bench.assertOutput(0, "reset");
            bench.power(bench.left(), 15);
            bench.assertOutput(0, "both inputs");
            bench.power(bench.right(), 0);
            bench.assertOutput(0, "reset released while the count input is on");
            bench.power(bench.left(), 0);
            bench.power(bench.left(), 15);
            bench.assertOutput(1, "the first pulse after a reset");
        }
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void counterPlacedNextToASignal(GameTestHelper helper) {
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.COUNTER.get(), Direction.NORTH);
        helper.setBlock(CircuitBench.CENTER, Blocks.AIR);
        bench.power(bench.left(), 15);
        helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.COUNTER.get());
        bench.assertOutput(0, "a signal from before it was placed");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void counterSurvivesReloading(GameTestHelper helper) {
        DeviceTests.checkReload(helper, 280, CircuitsBlocks.COUNTER.get().defaultBlockState(),
            (chunk, pos) -> {
                // Facing north, the count input is in the east
                for (int i = 0; i < 5; i++) {
                    chunk.set(pos.east(), Blocks.AIR.defaultBlockState());
                    chunk.set(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                }
                helper.assertValueEqual(chunk.output(pos), 5, "count before unloading");
            },
            (chunk, pos) -> {
                chunk.set(pos.above(), Blocks.STONE.defaultBlockState());
                chunk.clear(pos.above());
                helper.assertValueEqual(chunk.output(pos), 5, "count after loading, with the input still on");
                chunk.clear(pos.east());
                chunk.set(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.assertValueEqual(chunk.output(pos), 6, "count after a new pulse");
            });
    }
}
