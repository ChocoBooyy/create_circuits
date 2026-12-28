package dev.chocoboy.create_circuits.gametest.create;

import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.DeviceTests;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConstantWithCreateGameTests {

    @GameTest(template = "platform")
    public static void constantWithCreate(GameTestHelper helper) {
        CircuitBench.place(helper, CircuitsBlocks.CONSTANT.get(), Direction.NORTH);
        assertGoggles(helper, "Constant", "Output: 15", "Always outputs 15");
        DeviceTests.click(helper, true);
        assertGoggles(helper, "Constant", "Output: 14", "Always outputs 14");
        CreateToolGameTests.wrench(helper, CircuitBench.CENTER, Direction.UP, false);
        helper.assertBlockProperty(CircuitBench.CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        new CircuitBench(helper, CircuitsBlocks.CONSTANT.get(), Direction.EAST).assertOutput(14, "14 after turning");
        helper.succeed();
    }

    private static void assertGoggles(GameTestHelper helper, String... lines) {
        helper.assertValueEqual(CreateToolGameTests.goggles(helper), List.of(lines), "goggle text");
    }
}
