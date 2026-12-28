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
public class SelectorGameTests {

    @GameTest(template = "platform")
    public static void selectorSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.SELECTOR, "selector", Set.of("facing", "active", "input_a", "input_b", "input_control"), Set.of("Output"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void selectorPassesOneInput(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.SELECTOR.get(), facing);
            for (int left = 0; left <= 15; left++) {
                int right = (left * 7 + 3) % 16;
                bench.power(bench.left(), left);
                bench.power(bench.right(), right);
                for (int control : new int[] {0, 1, 15, 0}) {
                    bench.power(facing, control);
                    bench.assertOutput(control > 0 ? right : left, left + ", " + right + " and control " + control);
                }
            }
            bench.power(bench.left(), 0);
            bench.power(bench.right(), 0);
            bench.power(bench.outputSide(), 15);
            bench.assertOutput(0, "a signal only on its output side");
        }
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void selectorPlacedNextToSignals(GameTestHelper helper) {
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.SELECTOR.get(), Direction.NORTH);
        helper.setBlock(CircuitBench.CENTER, Blocks.AIR);
        bench.power(bench.left(), 4);
        bench.power(bench.right(), 11);
        bench.power(Direction.NORTH, 1);
        helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.SELECTOR.get());
        bench.assertOutput(11, "signals from before it was placed");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void selectorSurvivesReloading(GameTestHelper helper) {
        DeviceTests.checkReload(helper, 1060, CircuitsBlocks.SELECTOR.get().defaultBlockState(),
            (chunk, pos) -> {
                chunk.set(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            },
            (chunk, pos) -> {
                helper.assertValueEqual(chunk.output(pos), 15, "output after loading");
                chunk.clear(pos.north());
                helper.assertValueEqual(chunk.output(pos), 0, "output after the control input turned off");
            });
    }
}
