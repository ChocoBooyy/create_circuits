package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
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
public class RandomizerWithCreateGameTests {

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void randomizerWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.RANDOMIZER.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.RANDOMIZER.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> {
                CircuitBench.place(helper, CircuitsBlocks.RANDOMIZER.get(), Direction.NORTH);
                helper.setBlock(CircuitBench.CENTER.north(), AllBlocks.SHAFT.getDefaultState());
            })
            .thenIdle(3)
            .thenExecute(() -> {
                assertGoggles(helper, 0, 0);
                helper.<KineticBlockEntity>getBlockEntity(CircuitBench.CENTER.north()).setSpeed(256);
            })
            .thenIdle(10)
            .thenExecute(() -> {
                int value = bench.signalTo(bench.outputSide());
                assertGoggles(helper, 15, value);
                bench.power(Direction.EAST, 15);
                CreateToolGameTests.wrench(helper, CircuitBench.CENTER, Direction.UP, false);
                helper.assertBlockProperty(CircuitBench.CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
                turned.assertOutput(value, "a signal that was there before turning");
            })
            .thenSucceed();
    }

    private static void assertGoggles(GameTestHelper helper, int input, int output) {
        helper.assertValueEqual(CreateToolGameTests.goggles(helper),
            List.of("Randomizer", "Input: " + input, "Output: " + output, "The next pulse picks a new value"), "goggle text");
    }
}
