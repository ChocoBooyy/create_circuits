package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class InputMarkGameTests {

    @GameTest(template = "platform")
    public static void marksFollowTheInputs(GameTestHelper helper) {
        for (var device : CircuitBench.devices()) {
            if (device == CircuitsBlocks.CONSTANT || device == CircuitsBlocks.NUMBER_DISPLAY) continue;
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                CircuitBench bench = CircuitBench.place(helper, device.get(), facing);
                var state = helper.getBlockState(CircuitBench.CENTER);
                Map<BooleanProperty, Direction> inputs = new LinkedHashMap<>();
                boolean two = state.hasProperty(AbstractDeviceBlock.INPUT_B);
                inputs.put(AbstractDeviceBlock.INPUT_A, two ? bench.left() : facing);
                if (two) inputs.put(AbstractDeviceBlock.INPUT_B, bench.right());
                if (state.hasProperty(AbstractDeviceBlock.INPUT_CONTROL)) inputs.put(AbstractDeviceBlock.INPUT_CONTROL, facing);

                assertOnly(helper, inputs, null);
                inputs.forEach((input, side) -> {
                    bench.power(side, 1);
                    assertOnly(helper, inputs, input);
                    bench.power(side, 0);
                    assertOnly(helper, inputs, null);
                });
                bench.power(bench.outputSide(), 15);
                assertOnly(helper, inputs, null);
            }
        }
        helper.succeed();
    }

    private static void assertOnly(GameTestHelper helper, Map<BooleanProperty, Direction> inputs, BooleanProperty on) {
        var state = helper.getBlockState(CircuitBench.CENTER);
        for (BooleanProperty input : inputs.keySet()) {
            helper.assertValueEqual(state.getValue(input), input == on, input.getName() + " of " + state);
        }
    }

    @GameTest(template = "platform")
    public static void marksShowWhatIsThereAlready(GameTestHelper helper) {
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.DIVIDER.get(), Direction.NORTH);
        bench.power(bench.right(), 4);
        helper.setBlock(CircuitBench.CENTER, Blocks.AIR);
        helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.DIVIDER.get());
        helper.assertBlockProperty(CircuitBench.CENTER, AbstractDeviceBlock.INPUT_A, false);
        helper.assertBlockProperty(CircuitBench.CENTER, AbstractDeviceBlock.INPUT_B, true);
        helper.succeed();
    }
}
