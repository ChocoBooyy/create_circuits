package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerBE;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerMode;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class DividerGameTests {

    private static DividerBE divider(GameTestHelper helper) {
        return helper.getBlockEntity(CircuitBench.CENTER);
    }

    @GameTest(template = "platform")
    public static void dividerSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.DIVIDER, "divider",
            Set.of("facing", "active", "input_a", "input_b"), Set.of("Output", "Mode"));
        helper.assertValueEqual(List.of(DividerMode.values()).stream().map(DividerMode::getSerializedName).toList(),
            List.of("quotient", "remainder"), "saved names of the modes");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void dividerSetting(GameTestHelper helper) {
        CircuitBench.place(helper, CircuitsBlocks.DIVIDER.get(), Direction.NORTH);
        helper.assertValueEqual(divider(helper).describeSetting().getString(), "Mode: Quotient", "action bar text");
        DeviceTests.checkSetting(helper, List.of(0, 1), 0, () -> divider(helper).getMode().ordinal());
        DeviceTests.click(helper, false);
        helper.assertValueEqual(divider(helper).describeSetting().getString(), "Mode: Remainder", "action bar text");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 400)
    public static void dividerDivides(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.DIVIDER.get(), facing);
            for (boolean remainder : new boolean[] {false, true}) {
                for (int a = 0; a <= 15; a++) {
                    bench.reload();
                    bench.power(bench.left(), a);
                    for (int b = 0; b <= 15; b++) {
                        bench.power(bench.right(), b);
                        int expected = b == 0 ? 0 : remainder ? a % b : a / b;
                        bench.assertOutput(expected, a + (remainder ? " mod " : " / ") + b);
                    }
                }
                bench.power(bench.left(), 14);
                bench.power(bench.right(), 4);
                DeviceTests.click(helper, false);
                bench.assertOutput(remainder ? 3 : 2, "14 and 4 after changing the mode");
            }
            bench.power(bench.left(), 0);
            bench.power(bench.right(), 0);
            for (Direction ignored : new Direction[] {facing, bench.outputSide()}) {
                bench.power(ignored, 15);
                bench.assertOutput(0, "a signal only on " + ignored);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void dividerSurvivesReloading(GameTestHelper helper) {
        // Facing north, left is east and right is west
        DeviceTests.checkReload(helper, 880, CircuitsBlocks.DIVIDER.get().defaultBlockState(),
            (chunk, pos) -> {
                ((DividerBE) chunk.blockEntity(pos)).step(1);
                chunk.set(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                chunk.set(pos.west(), CircuitsBlocks.CONSTANT.get().defaultBlockState());
                helper.assertValueEqual(chunk.output(pos), 0, "15 mod 15 before unloading");
            },
            (chunk, pos) -> {
                DividerBE divider = (DividerBE) chunk.blockEntity(pos);
                helper.assertValueEqual(divider.getMode(), DividerMode.REMAINDER, "mode after loading");
                helper.assertValueEqual(chunk.output(pos), 0, "output after loading");
                divider.step(1);
                helper.assertValueEqual(chunk.output(pos), 1, "15 / 15 after loading");
            });
    }
}
