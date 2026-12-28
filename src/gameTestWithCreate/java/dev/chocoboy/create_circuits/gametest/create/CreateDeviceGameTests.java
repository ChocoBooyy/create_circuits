package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateDeviceGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;
    private static final int MAX_DELAY = 10;

    private static void placeMachine(GameTestHelper helper, Block device, Direction side) {
        CircuitBench.place(helper, device, Direction.NORTH);
        helper.setBlock(CENTER.relative(side), AllBlocks.SHAFT.getDefaultState());
    }

    private static void speed(GameTestHelper helper, Direction side, int rpm) {
        helper.<KineticBlockEntity>getBlockEntity(CENTER.relative(side)).setSpeed(rpm);
    }

    private static void turn(GameTestHelper helper) {
        CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
    }

    private static void assertGoggles(GameTestHelper helper, String... lines) {
        helper.assertValueEqual(CreateToolGameTests.goggles(helper), List.of(lines), "goggle text");
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void clockWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.CLOCK.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.CLOCK.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.CLOCK.get(), Direction.NORTH))
            .thenIdle(3)
            .thenExecute(() -> {
                bench.assertOutput(15, "an idle machine");
                assertGoggles(helper, "Clock", "Input: 0", "Period: 20 ticks", "Output: 15", "On for 10 ticks, off for 10");
                speed(helper, Direction.NORTH, 256);
            })
            .thenIdle(3)
            .thenExecute(() -> {
                bench.assertOutput(0, "a running machine");
                assertGoggles(helper, "Clock", "Input: 15", "Period: 20 ticks", "Output: 0", "Paused by its input");
            })
            .thenExecute(() -> speed(helper, Direction.NORTH, 0))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> assertGoggles(helper, "Clock", "Input: 0", "Period: 20 ticks", "Output: 15", "On for 10 ticks, off for 10"))
            .thenExecute(() -> bench.power(Direction.EAST, 15))
            .thenExecute(() -> turn(helper))
            .thenExecute(() -> {
                helper.assertBlockProperty(CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
                turned.assertOutput(0, "a signal on its input after turning");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void counterWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.COUNTER.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.COUNTER.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.COUNTER.get(), bench.left()))
            .thenIdle(3)
            .thenExecute(() -> speed(helper, bench.left(), 256))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                bench.assertOutput(1, "a machine that started");
                assertGoggles(helper, "Counter", "Count (left): 15", "Reset (right): 0", "Output: 1", "1, the next pulse makes 2");
                speed(helper, bench.left(), 0);
            })
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> speed(helper, bench.left(), 256))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> bench.assertOutput(2, "a machine that started twice"))
            .thenExecute(() -> {
                bench.power(turned.left(), 15);
                turn(helper);
                turned.assertOutput(2, "a signal that was there before turning");
                bench.power(turned.right(), 3);
                assertGoggles(helper, "Counter", "Count (left): 15", "Reset (right): 3", "Output: 0", "Held at 0 by the reset input");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void flipFlopWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.T_FLIP_FLOP.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.T_FLIP_FLOP.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.T_FLIP_FLOP.get(), Direction.NORTH))
            .thenIdle(3)
            .thenExecute(() -> {
                assertGoggles(helper, "T Flip-Flop", "Input: 0", "Stored: Off", "Output: 0", "The next pulse turns it On");
                speed(helper, Direction.NORTH, 256);
            })
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                bench.assertOutput(15, "a machine that started");
                assertGoggles(helper, "T Flip-Flop", "Input: 15", "Stored: On", "Output: 15", "The next pulse turns it Off");
                bench.power(Direction.EAST, 15);
                turn(helper);
                turned.assertOutput(15, "a signal that was there before turning");
                bench.power(Direction.EAST, 0);
                bench.power(Direction.EAST, 15);
                turned.assertOutput(0, "a pulse after turning");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void comparatorWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.SIGNAL_COMPARATOR.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.SIGNAL_COMPARATOR.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.SIGNAL_COMPARATOR.get(), Direction.NORTH))
            .thenIdle(3)
            .thenExecute(() -> {
                assertGoggles(helper, "Signal Comparator", "Input: 0", "Threshold: 8", "Output: 0", "0 is below 8: Off");
                speed(helper, Direction.NORTH, 256);
            })
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                bench.assertOutput(15, "a machine at full speed");
                assertGoggles(helper, "Signal Comparator", "Input: 15", "Threshold: 8", "Output: 15", "15 is at least 8: On");
                turn(helper);
                turned.assertOutput(0, "no signal on its input after turning");
                bench.power(Direction.EAST, 8);
                turned.assertOutput(15, "a signal on its input after turning");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void displayWithCreate(GameTestHelper helper) {
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.NUMBER_DISPLAY.get(), Direction.WEST))
            .thenIdle(3)
            .thenExecute(() -> {
                assertGoggles(helper, "Number Display", "Input: 0", "Shows its strongest side");
                speed(helper, Direction.WEST, 256);
            })
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                helper.assertBlockProperty(CENTER, BlockStateProperties.POWER, 15);
                assertGoggles(helper, "Number Display", "Input: 15", "Shows its strongest side");
                turn(helper);
                helper.assertBlockProperty(CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
                helper.assertBlockProperty(CENTER, BlockStateProperties.POWER, 15);
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void cellWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.MEMORY_CELL.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.MEMORY_CELL.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.MEMORY_CELL.get(), bench.left()))
            .thenIdle(3)
            .thenExecute(() -> speed(helper, bench.left(), 256))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                bench.assertOutput(0, "a running machine before the pulse");
                assertGoggles(helper, "Memory Cell", "Value (left): 15", "Store (right): 0", "Output: 0", "The next pulse stores 15");
                bench.power(bench.right(), 3);
                bench.assertOutput(15, "the speed stored");
                assertGoggles(helper, "Memory Cell", "Value (left): 15", "Store (right): 3", "Output: 15", "The next pulse stores 15");
                bench.power(turned.right(), 15);
                turn(helper);
                turned.assertOutput(15, "a store signal that was there before turning");
                bench.power(turned.right(), 0);
                bench.power(turned.right(), 15);
                turned.assertOutput(0, "a pulse after turning");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void selectorWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.SELECTOR.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.SELECTOR.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> {
                placeMachine(helper, CircuitsBlocks.SELECTOR.get(), Direction.NORTH);
                bench.power(bench.left(), 4);
                bench.power(bench.right(), 11);
            })
            .thenIdle(3)
            .thenExecute(() -> {
                bench.assertOutput(4, "an idle machine as control");
                assertGoggles(helper, "Selector", "Left input: 4", "Right input: 11", "Control (back): 0", "Output: 4",
                    "Control off: passes the left input");
                speed(helper, Direction.NORTH, 256);
            })
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                bench.assertOutput(11, "a running machine as control");
                assertGoggles(helper, "Selector", "Left input: 4", "Right input: 11", "Control (back): 15", "Output: 11",
                    "Control on: passes the right input");
                turn(helper);
                turned.assertOutput(15, "other inputs after turning");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void delayWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.DELAY.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.DELAY.get(), Direction.EAST);
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.DELAY.get(), Direction.NORTH))
            .thenIdle(3)
            .thenExecute(() -> speed(helper, Direction.NORTH, 256))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                bench.assertOutput(0, "a machine that just started");
                assertGoggles(helper, "Delay", "Input: 15", "Delay: 20 ticks", "Output: 0", "Passes its input on after 20 ticks");
            })
            .thenIdle(20)
            .thenExecute(() -> {
                bench.assertOutput(15, "a machine that started a while ago");
                bench.power(Direction.EAST, 6);
                turn(helper);
                turned.assertOutput(15, "a new input that is on its way");
            })
            .thenIdle(20)
            .thenExecute(() -> turned.assertOutput(6, "the input after turning"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void pulseWithCreate(GameTestHelper helper) {
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.PULSE.get(), Direction.NORTH);
        CircuitBench turned = new CircuitBench(helper, CircuitsBlocks.PULSE.get(), Direction.EAST);
        int[] ticksOn = {0};
        helper.startSequence()
            .thenExecute(() -> placeMachine(helper, CircuitsBlocks.PULSE.get(), Direction.NORTH))
            .thenIdle(3)
            .thenExecute(() -> speed(helper, Direction.NORTH, 256))
            .thenExecuteFor(MAX_DELAY, () -> {
                if (bench.signalTo(bench.outputSide()) > 0) ticksOn[0]++;
            })
            .thenExecute(() -> {
                helper.assertValueEqual(ticksOn[0], 2, "ticks with an output after the machine started");
                assertGoggles(helper, "Pulse", "Input: 15", "Output: 0", "Turns on for 2 ticks when its input turns on");
                bench.power(Direction.EAST, 15);
                turn(helper);
                turned.assertOutput(0, "a signal that was there before turning");
                bench.power(Direction.EAST, 0);
                bench.power(Direction.EAST, 15);
                turned.assertOutput(15, "a new signal after turning");
            })
            .thenSucceed();
    }
}
