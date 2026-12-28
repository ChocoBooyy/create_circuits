package dev.chocoboy.create_circuits.compat.create.ponder.scenes;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.BACK;
import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.DEVICE;
import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.LEFT;
import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.NUMBER;
import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.RIGHT;

public final class DeviceScenes {

    private DeviceScenes() {}

    public static void clock(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "clock", "Keeping time with the Clock", CircuitsBlocks.CLOCK.get(), BACK);
        scene.say(DEVICE, "The Clock turns its output on and off in a steady rhythm", () -> blink(scene, 3, 15), 90);
        scene.click(DEVICE);
        scene.say(DEVICE, "Click it with an empty hand to change the period, from 4 to 200 ticks. Sneak to go back",
            () -> blink(scene, 10, 5), 100);
        scene.lever(BACK, 15);
        scene.output(0);
        scene.say(BACK, "A signal on its input stops the Clock");
        scene.lever(BACK, 0);
        scene.say(DEVICE, "It starts again as soon as the signal is gone", () -> blink(scene, 10, 5), 100);
    }

    private static void blink(DeviceScene scene, int times, int ticks) {
        for (int i = 0; i < times; i++) {
            scene.output(15);
            scene.scene.idle(ticks);
            scene.output(0);
            scene.scene.idle(ticks);
        }
    }

    public static void counter(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "counter", "Counting pulses with the Counter", CircuitsBlocks.COUNTER.get(), LEFT, RIGHT);
        scene.say(DEVICE, "The Counter outputs the number of pulses it got on its left input");
        scene.say(LEFT, "Every time the signal turns on, the output goes up by one", () -> count(scene, 1, 4), 80);
        scene.say(NUMBER, "After 15 it starts again at 0", () -> {
            scene.output(14);
            count(scene, 15, 17);
        }, 60);
        scene.pulse(RIGHT, () -> scene.output(0));
        scene.say(RIGHT, "A signal on the right input sets it back to 0 at any time");
    }

    private static void count(DeviceScene scene, int from, int to) {
        for (int value = from; value <= to; value++) {
            int output = value % 16;
            scene.pulse(LEFT, () -> scene.output(output));
        }
    }

    public static void tFlipFlop(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "t_flip_flop", "Switching with the T Flip-Flop", CircuitsBlocks.T_FLIP_FLOP.get(), BACK);
        scene.say(DEVICE, "The T Flip-Flop turns a button into a switch");
        scene.pulse(BACK, () -> scene.output(15));
        scene.say(NUMBER, "A pulse on the input turns the output on, and it stays on");
        scene.pulse(BACK, () -> scene.output(0));
        scene.say(NUMBER, "The next pulse turns it off again");
    }

    public static void signalComparator(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "signal_comparator", "Checking the strength with the Signal Comparator",
            CircuitsBlocks.SIGNAL_COMPARATOR.get(), BACK);
        scene.say(DEVICE, "The Signal Comparator checks whether its input is at least as strong as the value you set");
        scene.click(DEVICE);
        scene.say(DEVICE, "Click it with an empty hand to raise the value, and sneak to lower it. Here it is set to 8");
        scene.lever(BACK, 7);
        scene.say(BACK, "A signal of 7 is too weak, so the output stays off");
        scene.lever(BACK, 8);
        scene.output(15);
        scene.say(NUMBER, "From 8 on, the output is on at full strength");
    }

    public static void memoryCell(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "memory_cell", "Storing a signal with the Memory Cell",
            CircuitsBlocks.MEMORY_CELL.get(), LEFT, RIGHT);
        scene.say(DEVICE, "The Memory Cell stores a signal strength from 0 to 15 and keeps outputting it");
        scene.lever(LEFT, 9);
        scene.say(LEFT, "The left input is the value. On its own it changes nothing");
        scene.pulse(RIGHT, () -> scene.output(9));
        scene.say(RIGHT, "A pulse on the right input stores the value that is there at that moment");
        scene.lever(LEFT, 3);
        scene.say(NUMBER, "The output keeps the stored value, whatever the left input does");
        scene.pulse(RIGHT, () -> scene.output(3));
        scene.say(NUMBER, "The next pulse stores the new value");
    }

    public static void selector(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "selector", "Choosing a signal with the Selector",
            CircuitsBlocks.SELECTOR.get(), LEFT, RIGHT, BACK);
        scene.lever(LEFT, 4);
        scene.lever(RIGHT, 12);
        scene.output(4);
        scene.say(DEVICE, "The Selector passes on one of its two inputs, at the same strength");
        scene.say(LEFT, "Normally that is the left input");
        scene.lever(BACK, 15);
        scene.output(12);
        scene.say(BACK, "While the control input at the back is on, it is the right input");
        scene.lever(BACK, 0);
        scene.output(4);
        scene.say(NUMBER, "Turn the control off, and the left input is back");
    }

    public static void delay(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "delay", "Waiting with the Delay", CircuitsBlocks.DELAY.get(), BACK);
        scene.say(DEVICE, "The Delay passes its input on later, at the same strength");
        scene.say(BACK, "Every change arrives at the output after the same time", () -> {
            scene.lever(BACK, 6);
            scene.scene.idle(20);
            scene.output(6);
            scene.scene.idle(20);
            scene.lever(BACK, 0);
            scene.scene.idle(20);
            scene.output(0);
        }, 60);
        scene.click(DEVICE);
        scene.say(DEVICE, "Click it with an empty hand to change the delay, from 2 to 200 ticks. Sneak to go back");
        scene.say(NUMBER, "Short pulses are not lost: they all come out in the same order", () -> {
            scene.lever(BACK, 15);
            scene.scene.idle(10);
            scene.lever(BACK, 0);
            scene.scene.idle(10);
            scene.lever(BACK, 5);
            scene.scene.idle(10);
            scene.lever(BACK, 0);
            scene.scene.idle(10);
            scene.output(15);
            scene.scene.idle(10);
            scene.output(0);
            scene.scene.idle(10);
            scene.output(5);
            scene.scene.idle(10);
            scene.output(0);
        }, 70);
    }

    public static void pulse(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "pulse", "Shortening signals with the Pulse", CircuitsBlocks.PULSE.get(), BACK);
        scene.say(DEVICE, "The Pulse turns any signal into a short one of 2 ticks");
        flash(scene);
        scene.say(BACK, "It turns on once when the input turns on, however long the input stays on");
        scene.lever(BACK, 0);
        scene.say(BACK, "Turning the input off does nothing, but makes it ready for the next pulse");
        flash(scene);
        scene.say(NUMBER, "Useful for a Counter, a Memory Cell or anything else that should happen just once");
    }

    private static void flash(DeviceScene scene) {
        scene.lever(BACK, 15);
        scene.output(15);
        scene.scene.idle(2);
        scene.output(0);
        scene.scene.idle(10);
    }

    public static void constant(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "constant", "Setting a value with the Constant", CircuitsBlocks.CONSTANT.get());
        scene.output(15);
        scene.say(DEVICE, "The Constant always outputs the value you set, and needs no input");
        scene.click(DEVICE);
        scene.output(0);
        scene.say(DEVICE, "Click it with an empty hand to go one up. After 15 comes 0");
        for (int value = 1; value <= 6; value++) {
            scene.click(DEVICE);
            scene.output(value);
        }
        scene.scene.idle(20);
        scene.say(NUMBER, "Every strength from 0 to 15 is possible, for example as an input for the arithmetic blocks");
        scene.click(DEVICE);
        scene.output(5);
        scene.say(DEVICE, "Sneak and click to go one down");
    }

    public static void divider(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "divider", "Dividing redstone with the Divider", CircuitsBlocks.DIVIDER.get(), LEFT, RIGHT);
        scene.say(DEVICE, "The Divider divides its left input by its right input");
        scene.lever(LEFT, 13);
        scene.lever(RIGHT, 4);
        scene.output(3);
        scene.say(NUMBER, "13 divided by 4 gives 3, rounded down");
        scene.click(DEVICE);
        scene.output(1);
        scene.say(DEVICE, "Click it with an empty hand to get the remainder instead: 13 is 3 times 4, and 1 is left");
        scene.lever(RIGHT, 0);
        scene.output(0);
        scene.say(RIGHT, "Dividing by 0 gives 0");
    }

    public static void randomizer(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = DeviceScene.of(builder, util, "randomizer", "Rolling the dice with the Randomizer", CircuitsBlocks.RANDOMIZER.get(), BACK);
        scene.say(DEVICE, "The Randomizer picks a random strength from 0 to 15");
        scene.pulse(BACK, () -> scene.output(11));
        scene.say(BACK, "Every pulse on the input picks a new one");
        scene.say(NUMBER, "The output stays the same until the next pulse", () -> {
            for (int value : new int[] {2, 14, 7}) {
                scene.pulse(BACK, () -> scene.output(value));
            }
        }, 60);
    }

    public static void numberDisplay(SceneBuilder builder, SceneBuildingUtil util) {
        BlockPos display = new BlockPos(2, 1, 2);
        BlockPos west = display.west();
        BlockPos east = display.east();
        DeviceScene scene = new DeviceScene(builder, util, "number_display", "Reading signals with the Number Display");
        scene.place(display, CircuitsBlocks.NUMBER_DISPLAY.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        scene.placeLever(west);
        scene.placeLever(east);
        scene.show();
        scene.say(display, "The Number Display shows the strength of a signal next to it");
        scene.lever(west, 6);
        display(scene, display, 6);
        scene.say(west, "It reads all four sides");
        scene.lever(east, 13);
        display(scene, display, 13);
        scene.say(east, "With more than one signal, it shows the strongest");
        scene.lever(east, 0);
        display(scene, display, 6);
        scene.say(display, "It has no output of its own, so it changes nothing in your circuit");
    }

    private static void display(DeviceScene scene, BlockPos pos, int value) {
        scene.scene.world().modifyBlock(pos, state -> state.setValue(BlockStateProperties.POWER, value), false);
    }
}
