package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.comparison.comparator.SignalComparatorBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Set;
import java.util.stream.IntStream;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class SignalComparatorGameTests {

    private static SignalComparatorBE comparator(GameTestHelper helper) {
        return helper.getBlockEntity(CircuitBench.CENTER);
    }

    @GameTest(template = "platform")
    public static void comparatorSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.SIGNAL_COMPARATOR, "signal_comparator",
            Set.of("facing", "active", "input_a"), Set.of("Output", "Threshold"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void comparatorSetting(GameTestHelper helper) {
        CircuitBench.place(helper, CircuitsBlocks.SIGNAL_COMPARATOR.get(), Direction.NORTH);
        DeviceTests.checkSetting(helper, IntStream.rangeClosed(1, 15).boxed().toList(), 8, () -> comparator(helper).getThreshold());
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void comparatorCompares(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.SIGNAL_COMPARATOR.get(), facing);
            for (int i = 0; i < 15; i++) {
                int threshold = comparator(helper).getThreshold();
                for (int strength = 0; strength <= 15; strength++) {
                    bench.power(facing, strength);
                    bench.assertOutput(strength >= threshold ? 15 : 0, strength + " and threshold " + threshold);
                }
                bench.power(facing, threshold);
                DeviceTests.click(helper, false);
                bench.assertOutput(threshold == 15 ? 15 : 0, "input " + threshold + " after raising the threshold");
            }
            bench.power(facing, 0);
            for (Direction ignored : new Direction[] {bench.left(), bench.right(), bench.outputSide()}) {
                bench.power(ignored, 15);
                bench.assertOutput(0, "a signal only on " + ignored);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void comparatorSurvivesReloading(GameTestHelper helper) {
        DeviceTests.checkReload(helper, 400, CircuitsBlocks.SIGNAL_COMPARATOR.get().defaultBlockState(),
            (chunk, pos) -> {
                SignalComparatorBE comparator = (SignalComparatorBE) chunk.blockEntity(pos);
                while (comparator.getThreshold() != 13) comparator.step(1);
                chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            },
            (chunk, pos) -> {
                helper.assertValueEqual(((SignalComparatorBE) chunk.blockEntity(pos)).getThreshold(), 13, "threshold after loading");
                helper.assertValueEqual(chunk.output(pos), 15, "output after loading");
                chunk.clear(pos.north());
                helper.assertValueEqual(chunk.output(pos), 0, "output after the input turned off");
            });
    }
}
