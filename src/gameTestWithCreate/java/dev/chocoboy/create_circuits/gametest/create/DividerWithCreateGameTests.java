package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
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
public class DividerWithCreateGameTests {

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void dividerWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.DIVIDER.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.DIVIDER.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> {
                CircuitBench.place(helper, CircuitsBlocks.DIVIDER.get(), Direction.NORTH);
                helper.setBlock(CircuitBench.CENTER.relative(bench.left()), AllBlocks.SHAFT.getDefaultState());
                bench.power(bench.right(), 4);
            })
            .thenIdle(3)
            .thenExecute(() -> {
                bench.assertOutput(0, "an idle machine");
                helper.<KineticBlockEntity>getBlockEntity(CircuitBench.CENTER.relative(bench.left())).setSpeed(256);
            })
            .thenIdle(10)
            .thenExecute(() -> {
                bench.assertOutput(3, "a machine at full speed divided by 4");
                assertGoggles(helper, "Divider", "Left input: 15", "Right input: 4", "Mode: Quotient", "Output: 3", "15 ÷ 4 = 3");
                bench.power(bench.right(), 8);
                DeviceTests.click(helper, false);
                assertGoggles(helper, "Divider", "Left input: 15", "Right input: 8", "Mode: Remainder", "Output: 7", "15 mod 8 = 7");
                bench.power(bench.right(), 0);
                assertGoggles(helper, "Divider", "Left input: 15", "Right input: 0", "Mode: Remainder", "Output: 0", "Dividing by 0 gives 0");

                bench.power(turned.left(), 9);
                bench.power(turned.right(), 5);
                CreateToolGameTests.wrench(helper, CircuitBench.CENTER, Direction.UP, false);
                helper.assertBlockProperty(CircuitBench.CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
                turned.assertOutput(4, "9 mod 5 on its inputs after turning");
            })
            .thenSucceed();
    }

    private static void assertGoggles(GameTestHelper helper, String... lines) {
        helper.assertValueEqual(CreateToolGameTests.goggles(helper), List.of(lines), "goggle text");
    }
}
