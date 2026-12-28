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
public class TFlipFlopGameTests {

    @GameTest(template = "platform")
    public static void flipFlopSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.T_FLIP_FLOP, "t_flip_flop", Set.of("facing", "active", "input_a"), Set.of("Output", "WasOn"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void flipFlopToggles(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.T_FLIP_FLOP.get(), facing);
            bench.assertOutput(0, "no pulse");
            for (int pulse = 1; pulse <= 5; pulse++) {
                int expected = pulse % 2 * 15;
                bench.power(facing, pulse);
                bench.assertOutput(expected, "pulse " + pulse);
                bench.power(facing, 15);
                bench.assertOutput(expected, "pulse " + pulse + " still on");
                bench.power(facing, 0);
                bench.assertOutput(expected, "pulse " + pulse + " over");
            }
            for (Direction ignored : new Direction[] {bench.left(), bench.right(), bench.outputSide()}) {
                bench.power(ignored, 15);
                bench.assertOutput(15, "a signal only on " + ignored);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void flipFlopSurvivesReloading(GameTestHelper helper) {
        DeviceTests.checkReload(helper, 340, CircuitsBlocks.T_FLIP_FLOP.get().defaultBlockState(),
            (chunk, pos) -> {
                chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.assertValueEqual(chunk.output(pos), 15, "output before unloading");
            },
            (chunk, pos) -> {
                chunk.set(pos.above(), Blocks.STONE.defaultBlockState());
                chunk.clear(pos.above());
                helper.assertValueEqual(chunk.output(pos), 15, "output after loading, with the input still on");
                chunk.clear(pos.north());
                chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.assertValueEqual(chunk.output(pos), 0, "output after a new pulse");
            });
    }
}
