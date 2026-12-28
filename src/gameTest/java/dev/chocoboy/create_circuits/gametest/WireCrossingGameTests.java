package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.wire.WireCrossingBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.WireNetworks;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class WireCrossingGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;

    private static void source(GameTestHelper helper, BlockPos pos, int strength) {
        helper.setBlock(pos, Blocks.TARGET);
        helper.setBlock(pos, Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strength));
    }

    private static void assertLanes(GameTestHelper helper, int northSouth, int eastWest) {
        for (int i = 0; i < 3; i++) WireNetworks.update(helper.getLevel());
        helper.assertBlockProperty(CENTER, WireCrossingBlock.NORTH_SOUTH, northSouth);
        helper.assertBlockProperty(CENTER, WireCrossingBlock.EAST_WEST, eastWest);
    }

    @GameTest(template = "platform")
    public static void crossingSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.WIRE_CROSSING, "wire_crossing", Set.of("north_south", "east_west"), Set.of());
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void crossingKeepsWiresApart(GameTestHelper helper) {
        helper.setBlock(CENTER, CircuitsBlocks.WIRE_CROSSING.get());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(CENTER.relative(side), CircuitsBlocks.CIRCUIT_WIRE.get());
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            boolean northSouth = side.getAxis() == Direction.Axis.Z;
            BlockPos source = CENTER.relative(side, 2);
            source(helper, source, 6);
            assertLanes(helper, northSouth ? 6 : 0, northSouth ? 0 : 6);
            for (Direction other : Direction.Plane.HORIZONTAL) {
                helper.assertBlockProperty(CENTER.relative(other), BlockStateProperties.POWER, other.getAxis() == side.getAxis() ? 6 : 0);
            }
            helper.setBlock(source, Blocks.AIR);
            assertLanes(helper, 0, 0);
        }
        source(helper, CENTER.north(2), 4);
        source(helper, CENTER.west(2), 9);
        assertLanes(helper, 4, 9);
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void crossingWithDustAndGates(GameTestHelper helper) {
        helper.setBlock(CENTER, CircuitsBlocks.WIRE_CROSSING.get());
        for (BlockPos dust : List.of(CENTER.north(), CENTER.south())) {
            helper.setBlock(dust.below(), Blocks.STONE);
            helper.setBlock(dust, Blocks.REDSTONE_WIRE);
        }
        helper.setBlock(CENTER.east(), CircuitsBlocks.NOT_GATE.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        source(helper, CENTER.north(2), 10);
        assertLanes(helper, 10, 0);
        helper.assertBlockProperty(CENTER.south(), BlockStateProperties.POWER, 10);
        source(helper, CENTER.west(), 3);
        assertLanes(helper, 10, 3);
        helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(CENTER.east()), Direction.WEST), 0, "NOT gate with a signal");
        source(helper, CENTER.north(2), 0);
        assertLanes(helper, 0, 3);
        helper.assertBlockProperty(CENTER.south(), BlockStateProperties.POWER, 0);
        source(helper, CENTER.west(), 0);
        assertLanes(helper, 0, 0);
        helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(CENTER.east()), Direction.WEST), 15, "NOT gate without a signal");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void crossingSurvivesReloading(GameTestHelper helper) {
        DeviceTests.checkReload(helper, 700, CircuitsBlocks.WIRE_CROSSING.get().defaultBlockState(),
            (chunk, pos) -> chunk.set(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState()),
            (chunk, pos) -> {
                helper.assertValueEqual(chunk.state(pos).getValue(WireCrossingBlock.NORTH_SOUTH), 15, "north to south after loading");
                helper.assertValueEqual(chunk.state(pos).getValue(WireCrossingBlock.EAST_WEST), 0, "east to west after loading");
                chunk.clear(pos.north());
                WireNetworks.update(helper.getLevel());
                helper.assertValueEqual(chunk.state(pos).getValue(WireCrossingBlock.NORTH_SOUTH), 0, "without the source");
            });
    }
}
