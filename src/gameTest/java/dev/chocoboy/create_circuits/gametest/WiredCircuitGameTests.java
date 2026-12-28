package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class WiredCircuitGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;
    private static final BlockPos INPUT = CENTER.north();

    private static void placeLoop(GameTestHelper helper, Block circuit) {
        helper.setBlock(CENTER, circuit.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        for (BlockPos pos : new BlockPos[] {CENTER.south(), CENTER.south().east(), CENTER.south().east(2), CENTER.east(2),
                CENTER.north().east(2), CENTER.north().east(), INPUT}) {
            helper.setBlock(pos, CircuitsBlocks.CIRCUIT_WIRE.get());
        }
    }

    private static int power(GameTestHelper helper) {
        return helper.getBlockState(INPUT).getValue(BlockStateProperties.POWER);
    }

    private static void source(GameTestHelper helper, int strength) {
        BlockPos pos = INPUT.west();
        helper.setBlock(pos, Blocks.TARGET);
        helper.setBlock(pos, Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strength));
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void delayInAWireLoop(GameTestHelper helper) {
        placeLoop(helper, CircuitsBlocks.DELAY.get());
        source(helper, 6);
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> source(helper, 0))
            .thenIdle(2)
            .thenExecute(() -> helper.assertValueEqual(power(helper), 0, "between two rounds"))
            .thenIdle(DelayBE.DEFAULT_DELAY - 4)
            .thenExecute(() -> helper.assertValueEqual(power(helper), 6, "first round"))
            .thenIdle(5)
            .thenExecute(() -> helper.assertValueEqual(power(helper), 0, "after the first round"))
            .thenExecute(() -> helper.setBlock(CENTER, Blocks.AIR))
            .thenExecuteFor(40, () -> helper.assertValueEqual(power(helper), 0, "without the delay"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void pulseInAWireLoop(GameTestHelper helper) {
        placeLoop(helper, CircuitsBlocks.PULSE.get());
        source(helper, 9);
        helper.startSequence()
            .thenIdle(10)
            .thenExecute(() -> helper.assertValueEqual(power(helper), 9, "with the source on"))
            .thenExecute(() -> source(helper, 0))
            .thenIdle(10)
            .thenExecuteFor(20, () -> helper.assertValueEqual(power(helper), 0, "with the source off"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void selectorInAWireLoop(GameTestHelper helper) {
        placeLoop(helper, CircuitsBlocks.SELECTOR.get());
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.SELECTOR.get(), Direction.NORTH);
        bench.power(bench.right(), 7);
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.assertValueEqual(power(helper), 0, "before the start"))
            .thenExecute(() -> source(helper, 5))
            .thenIdle(5)
            .thenExecute(() -> helper.assertValueEqual(power(helper), 7, "with the start signal"))
            .thenExecute(() -> source(helper, 0))
            .thenIdle(5)
            .thenExecuteFor(10, () -> helper.assertValueEqual(power(helper), 7, "held by itself"))
            .thenExecute(() -> bench.power(bench.right(), 0))
            .thenIdle(5)
            .thenExecuteFor(10, () -> helper.assertValueEqual(power(helper), 0, "with the right input off"))
            .thenSucceed();
    }
}
