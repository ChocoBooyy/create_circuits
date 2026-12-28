package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.values.constant.ConstantBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Set;
import java.util.stream.IntStream;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConstantGameTests {

    private static ConstantBE constant(GameTestHelper helper) {
        return helper.getBlockEntity(CircuitBench.CENTER);
    }

    @GameTest(template = "platform")
    public static void constantSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.CONSTANT, "constant",
            Set.of("facing", "active"), Set.of("Output", "Value"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void constantSetting(GameTestHelper helper) {
        CircuitBench.place(helper, CircuitsBlocks.CONSTANT.get(), Direction.NORTH);
        DeviceTests.checkSetting(helper, IntStream.rangeClosed(0, 15).boxed().toList(), 15, () -> constant(helper).getValue());
        helper.assertValueEqual(constant(helper).describeSetting().getString(), "Value: 15", "action bar text");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void constantOutputsItsValue(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.CONSTANT.get(), facing);
            for (int i = 0; i < 16; i++) {
                int value = (15 + i) % 16;
                bench.assertOutput(value, "value " + value);
                helper.assertBlockProperty(CircuitBench.CENTER, AbstractDeviceBlock.ACTIVE, value > 0);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    bench.power(side, 15 - value);
                    bench.assertOutput(value, "value " + value + " and a signal on " + side);
                    bench.power(side, 0);
                }
                DeviceTests.click(helper, false);
            }
            bench.assertOutput(15, "the first value again");
        }
        helper.succeed();
    }

    /** 0 is also what a missing number loads as. */
    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void constantZeroSurvivesReloading(GameTestHelper helper) {
        checkReload(helper, 1000, 0);
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void constantSurvivesReloading(GameTestHelper helper) {
        checkReload(helper, 1060, 6);
    }

    private static void checkReload(GameTestHelper helper, int offset, int value) {
        DeviceTests.checkReload(helper, offset, CircuitsBlocks.CONSTANT.get().defaultBlockState(),
            (chunk, pos) -> {
                ConstantBE constant = (ConstantBE) chunk.blockEntity(pos);
                while (constant.getValue() != value) constant.step(1);
                helper.assertValueEqual(chunk.output(pos), value, "output before unloading");
            },
            (chunk, pos) -> {
                helper.assertValueEqual(((ConstantBE) chunk.blockEntity(pos)).getValue(), value, "value after loading");
                helper.assertValueEqual(chunk.output(pos), value, "output after loading");
            });
    }
}
