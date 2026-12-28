package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class MemoryCellGameTests {

    @GameTest(template = "platform")
    public static void cellSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.MEMORY_CELL, "memory_cell", Set.of("facing", "active", "input_a", "input_b"), Set.of("Output", "WasOn"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void cellStoresOnAPulse(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.MEMORY_CELL.get(), facing);
            int stored = 0;
            for (int value : new int[] {15, 9, 1, 0, 2, 14, 0}) {
                bench.power(bench.left(), value);
                bench.assertOutput(stored, "value " + value + " before the pulse");
                bench.power(bench.right(), value % 15 + 1);
                stored = value;
                bench.assertOutput(stored, "value " + value + " stored");
                bench.power(bench.left(), 15 - value);
                bench.power(bench.right(), 15 - value % 15);
                bench.assertOutput(stored, "another value while the store input is still on");
                bench.power(bench.right(), 0);
                bench.assertOutput(stored, "the pulse over");
            }
            for (Direction ignored : new Direction[] {facing, bench.outputSide()}) {
                bench.power(ignored, 15);
                bench.assertOutput(0, "a signal only on " + ignored);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void cellPlacedNextToASignal(GameTestHelper helper) {
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.MEMORY_CELL.get(), Direction.NORTH);
        helper.setBlock(CircuitBench.CENTER, Blocks.AIR);
        bench.power(bench.left(), 7);
        bench.power(bench.right(), 15);
        helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.MEMORY_CELL.get());
        bench.assertOutput(0, "signals from before it was placed");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void cellSurvivesReloading(GameTestHelper helper) {
        // Facing north, the value is in the east and the pulse in the west
        DeviceTests.checkReload(helper, 1000, CircuitsBlocks.MEMORY_CELL.get().defaultBlockState(),
            (chunk, pos) -> {
                chunk.set(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                chunk.set(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                chunk.clear(pos.east());
                helper.assertValueEqual(chunk.output(pos), 15, "output before unloading");
            },
            (chunk, pos) -> {
                chunk.set(pos.above(), Blocks.STONE.defaultBlockState());
                chunk.clear(pos.above());
                helper.assertValueEqual(chunk.output(pos), 15, "output after loading, with the store input still on");
                chunk.clear(pos.west());
                chunk.set(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.assertValueEqual(chunk.output(pos), 0, "output after a new pulse");
            });
    }
}
