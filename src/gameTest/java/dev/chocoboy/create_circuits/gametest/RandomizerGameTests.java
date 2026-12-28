package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class RandomizerGameTests {

    /** The chance of a missing value is below 1 in 10^50. */
    private static final int MAX_PULSES = 2000;

    private static int output(CircuitBench bench) {
        return bench.signalTo(bench.outputSide());
    }

    @GameTest(template = "platform")
    public static void randomizerSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.RANDOMIZER, "randomizer",
            Set.of("facing", "active", "input_a"), Set.of("Output", "WasOn"));
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 400)
    public static void randomizerPicksAndHolds(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.RANDOMIZER.get(), facing);
            bench.assertOutput(0, "no pulse yet");
            Set<Integer> seen = new HashSet<>();
            for (int pulse = 1; seen.size() < 16; pulse++) {
                helper.assertTrue(pulse <= MAX_PULSES, "only " + seen + " after " + MAX_PULSES + " pulses");
                if (pulse % 30 == 0) bench.reload();
                bench.power(facing, pulse % 15 + 1);
                int value = output(bench);
                helper.assertTrue(value >= 0 && value <= 15, "picked " + value);
                seen.add(value);
                for (int strength = 1; strength <= 15; strength++) {
                    bench.power(facing, strength);
                    bench.assertOutput(value, "pulse " + pulse + " still on, now " + strength);
                }
                helper.setBlock(CircuitBench.CENTER.above(), pulse % 2 == 0 ? Blocks.STONE : Blocks.AIR);
                bench.assertOutput(value, "pulse " + pulse + " still on");
                bench.power(facing, 0);
                bench.assertOutput(value, "pulse " + pulse + " over");
            }
            int value = output(bench);
            for (Direction ignored : new Direction[] {bench.left(), bench.right(), bench.outputSide()}) {
                for (int i = 0; i < 20; i++) {
                    bench.power(ignored, 15);
                    bench.assertOutput(value, "a signal only on " + ignored);
                    bench.power(ignored, 0);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void randomizerPlacedNextToASignal(GameTestHelper helper) {
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.RANDOMIZER.get(), Direction.NORTH);
        // A pulse can pick 0, so try more than once
        for (int i = 0; i < 50; i++) {
            helper.setBlock(CircuitBench.CENTER, Blocks.AIR);
            bench.power(Direction.NORTH, 15);
            helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.RANDOMIZER.get());
            bench.assertOutput(0, "a signal from before it was placed");
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void randomizerSurvivesReloading(GameTestHelper helper) {
        int[] picked = new int[1];
        DeviceTests.checkReload(helper, 940, CircuitsBlocks.RANDOMIZER.get().defaultBlockState(),
            (chunk, pos) -> {
                // 0 is also the start value
                for (int i = 0; i < MAX_PULSES && picked[0] == 0; i++) {
                    chunk.clear(pos.north());
                    chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                    picked[0] = chunk.output(pos);
                }
                helper.assertTrue(picked[0] > 0, "only picked 0");
            },
            (chunk, pos) -> {
                for (int i = 0; i < 50; i++) {
                    chunk.set(pos.above(), Blocks.STONE.defaultBlockState());
                    chunk.clear(pos.above());
                    helper.assertValueEqual(chunk.output(pos), picked[0], "value after loading, with the input still on");
                }
                Set<Integer> seen = new HashSet<>();
                for (int i = 0; i < MAX_PULSES && seen.size() < 2; i++) {
                    chunk.clear(pos.north());
                    chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                    seen.add(chunk.output(pos));
                }
                helper.assertValueEqual(seen.size(), 2, "different values from new pulses after loading");
            });
    }
}
