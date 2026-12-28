package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class NumberDisplayGameTests {

    private static void assertShows(GameTestHelper helper, int expected) {
        helper.assertBlockProperty(CircuitBench.CENTER, NumberDisplayBlock.POWER, expected);
    }

    @GameTest(template = "platform")
    public static void displaySavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.NUMBER_DISPLAY, "number_display", Set.of("facing", "power"), Set.of("Output"));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void displayShowsStrongestSide(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.NUMBER_DISPLAY.get(), facing);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int strength = 15; strength >= 0; strength--) {
                    bench.power(side, strength);
                    assertShows(helper, strength);
                    for (Direction to : Direction.values()) {
                        helper.assertValueEqual(bench.signalTo(to), 0, "signal to " + to);
                    }
                }
            }
            bench.power(Direction.NORTH, 3);
            bench.power(Direction.EAST, 11);
            bench.power(Direction.SOUTH, 7);
            assertShows(helper, 11);
            bench.power(Direction.EAST, 0);
            assertShows(helper, 7);
            helper.assertBlockProperty(CircuitBench.CENTER, BlockStateProperties.HORIZONTAL_FACING, facing);
            helper.assertFalse(helper.getBlockState(CircuitBench.CENTER).hasAnalogOutputSignal(), "a comparator can read it");
        }
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void displayReadsCircuits(GameTestHelper helper) {
        BlockPos constant = CircuitBench.CENTER.south();
        helper.setBlock(constant, CircuitsBlocks.CONSTANT.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.NUMBER_DISPLAY.get());
        assertShows(helper, 15);
        Adjustable setting = (Adjustable) helper.getLevel().getBlockEntity(helper.absolutePos(constant));
        setting.step(1);
        assertShows(helper, 0);
        setting.step(1);
        assertShows(helper, 1);
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void displayReadsDust(GameTestHelper helper) {
        BlockPos dust = CircuitBench.CENTER.west();
        CircuitBench.place(helper, CircuitsBlocks.NUMBER_DISPLAY.get(), Direction.NORTH);
        helper.setBlock(dust.below(), Blocks.STONE);
        helper.setBlock(dust, Blocks.REDSTONE_WIRE);
        helper.setBlock(dust.north(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(CircuitBench.CENTER.east(), CircuitsBlocks.NUMBER_DISPLAY.get());
        helper.assertTrue(helper.getBlockState(dust).getValue(RedStoneWireBlock.EAST).isConnected(), "dust does not connect");
        assertShows(helper, 15);
        helper.assertBlockProperty(CircuitBench.CENTER.east(), NumberDisplayBlock.POWER, 0);
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void displaySurvivesReloading(GameTestHelper helper) {
        DeviceTests.checkReload(helper, 460, CircuitsBlocks.NUMBER_DISPLAY.get().defaultBlockState(),
            (chunk, pos) -> {
                chunk.set(pos.east(), Blocks.TARGET.defaultBlockState());
                chunk.set(pos.east(), Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, 9));
            },
            (chunk, pos) -> {
                helper.assertValueEqual(chunk.state(pos).getValue(NumberDisplayBlock.POWER), 9, "number after loading");
                chunk.clear(pos.east());
                helper.assertValueEqual(chunk.state(pos).getValue(NumberDisplayBlock.POWER), 0, "number without a signal");
            });
    }
}
