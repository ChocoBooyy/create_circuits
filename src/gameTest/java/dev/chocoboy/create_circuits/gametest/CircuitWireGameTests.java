package dev.chocoboy.create_circuits.gametest;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.content.blocks.memory.counter.CounterBE;
import dev.chocoboy.create_circuits.content.blocks.wire.CircuitWireBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.WireNetworks;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CircuitWireGameTests {

    /** A signal at (0, 0) would trigger the structure block. */
    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    private static void wire(GameTestHelper helper, BlockPos... positions) {
        for (BlockPos pos : positions) helper.setBlock(pos, CircuitsBlocks.CIRCUIT_WIRE.get());
    }

    private static void dust(GameTestHelper helper, BlockPos... positions) {
        for (BlockPos pos : positions) {
            helper.setBlock(pos.below(), Blocks.STONE);
            helper.setBlock(pos, Blocks.REDSTONE_WIRE);
        }
    }

    private static void source(GameTestHelper helper, BlockPos pos, int strength) {
        helper.setBlock(pos, Blocks.TARGET);
        helper.setBlock(pos, Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strength));
    }

    private static void update(GameTestHelper helper) {
        for (int i = 0; i < 3; i++) WireNetworks.update(helper.getLevel());
    }

    private static void assertPower(GameTestHelper helper, int expected, String when, BlockPos... positions) {
        update(helper);
        for (BlockPos pos : positions) {
            helper.assertValueEqual(helper.getBlockState(pos).getValue(BlockStateProperties.POWER), expected, "power at " + pos + ", " + when);
        }
    }

    @GameTest(template = "platform")
    public static void wireSavedNames(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.CIRCUIT_WIRE, "circuit_wire",
            Set.of("north", "east", "south", "west", "power"), Set.of());
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void wireStrongestSourceWins(GameTestHelper helper) {
        wire(helper, at(1, 2), at(2, 2), at(3, 2));
        helper.setBlock(at(3, 3), Blocks.REDSTONE_LAMP);
        source(helper, at(1, 1), 4);
        source(helper, at(3, 1), 11);
        assertPower(helper, 11, "two sources", at(1, 2), at(2, 2), at(3, 2));
        helper.assertBlockProperty(at(3, 3), RedstoneLampBlock.LIT, true);
        source(helper, at(3, 1), 0);
        assertPower(helper, 4, "the weaker source left", at(1, 2), at(2, 2), at(3, 2));
        source(helper, at(1, 1), 0);
        assertPower(helper, 0, "no source left", at(1, 2), at(2, 2), at(3, 2));
        helper.startSequence()
            .thenIdle(6)
            .thenExecute(() -> helper.assertBlockProperty(at(3, 3), RedstoneLampBlock.LIT, false))
            .thenSucceed();
    }

    @GameTest(template = "platform")
    public static void wireShowsConnections(GameTestHelper helper) {
        wire(helper, at(2, 2), at(3, 2));
        dust(helper, at(2, 1));
        BlockState state = helper.getBlockState(at(2, 2));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.assertValueEqual(state.getValue(CircuitWireBlock.connection(side)),
                side == Direction.EAST || side == Direction.NORTH, "connection to " + side);
        }
        helper.setBlock(at(3, 2), Blocks.AIR);
        helper.assertBlockProperty(at(2, 2), CircuitWireBlock.connection(Direction.EAST), false);
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void wireDustFeedback(GameTestHelper helper) {
        wire(helper, at(1, 3), at(2, 3));
        dust(helper, at(1, 2), at(2, 2), at(3, 2), at(3, 3));
        source(helper, at(1, 4), 9);
        assertPower(helper, 9, "with dust around it", at(1, 3), at(2, 3), at(1, 2), at(2, 2), at(3, 3));
        source(helper, at(1, 4), 0);
        assertPower(helper, 0, "with the source off", at(1, 3), at(2, 3), at(1, 2), at(2, 2), at(3, 2), at(3, 3));

        for (BlockPos pos : List.of(at(1, 2), at(2, 2), at(3, 2), at(3, 3), at(2, 3))) helper.setBlock(pos, Blocks.AIR);
        wire(helper, at(2, 3), at(3, 3), at(3, 2));
        helper.setBlock(at(1, 2), Blocks.STONE);
        dust(helper, at(3, 1), at(2, 1), at(1, 1));
        dust(helper, at(1, 2).above());
        source(helper, at(1, 4), 9);
        assertPower(helper, 9, "with dust behind a block", at(1, 3), at(3, 2));
        source(helper, at(1, 4), 0);
        assertPower(helper, 0, "with dust behind a block and the source off", at(1, 3), at(3, 2), at(3, 1), at(1, 1));
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void wireTwoNetworksThroughDust(GameTestHelper helper) {
        wire(helper, at(0, 2), at(1, 2), at(3, 2), at(4, 2), at(0, 4), at(1, 4));
        dust(helper, at(2, 2), at(4, 3), at(4, 4), at(3, 4), at(2, 4), at(0, 3));
        source(helper, at(0, 1), 12);
        assertPower(helper, 12, "first network", at(0, 2), at(1, 2), at(2, 2), at(3, 2), at(4, 2), at(4, 3));
        assertPower(helper, 12, "third network, by the short way", at(0, 4), at(1, 4));
        source(helper, at(0, 1), 0);
        assertPower(helper, 0, "all off", at(0, 2), at(1, 2), at(2, 2), at(3, 2), at(4, 2), at(4, 3), at(0, 4), at(1, 4), at(3, 4));
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void wireAndGates(GameTestHelper helper) {
        BlockPos gate = at(2, 2);
        helper.setBlock(gate, CircuitsBlocks.OR_GATE.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        wire(helper, at(3, 2), at(2, 3));
        source(helper, at(3, 1), 5);
        assertPower(helper, 5, "gate input", at(3, 2));
        assertPower(helper, 15, "gate output", at(2, 3));
        source(helper, at(3, 1), 0);
        assertPower(helper, 0, "gate off", at(3, 2), at(2, 3));

        helper.setBlock(at(3, 1), Blocks.AIR);
        helper.setBlock(gate, CircuitsBlocks.NOT_GATE.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        wire(helper, at(3, 3), at(3, 2), at(3, 1), at(2, 1));
        int[] switches = {0};
        int[] last = {-1};
        helper.startSequence()
            .thenExecuteFor(40, () -> {
                int power = helper.getBlockState(at(2, 1)).getValue(BlockStateProperties.POWER);
                if (power != last[0]) switches[0]++;
                last[0] = power;
            })
            .thenExecute(() -> helper.assertTrue(switches[0] > 2, "the loop stands still"))
            .thenExecute(() -> helper.setBlock(gate, Blocks.AIR))
            .thenIdle(3)
            .thenExecute(() -> assertPower(helper, 0, "without the gate", at(2, 1), at(2, 3)))
            .thenSucceed();
    }

    @GameTest(template = "platform")
    public static void wireSplitAndJoin(GameTestHelper helper) {
        wire(helper, at(0, 2), at(1, 2), at(2, 2), at(3, 2), at(4, 2));
        source(helper, at(0, 1), 7);
        source(helper, at(4, 1), 13);
        assertPower(helper, 13, "joined", at(0, 2), at(4, 2));
        helper.setBlock(at(2, 2), Blocks.AIR);
        assertPower(helper, 7, "left half", at(0, 2), at(1, 2));
        assertPower(helper, 13, "right half", at(3, 2), at(4, 2));
        wire(helper, at(2, 2));
        assertPower(helper, 13, "joined again", at(0, 2), at(2, 2), at(4, 2));
        helper.setBlock(at(4, 1), Blocks.AIR);
        assertPower(helper, 7, "without the strong source", at(0, 2), at(4, 2));
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void wireLongDistance(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 520);
        List<BlockPos> path = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            for (int x = 0; x < 16; x++) path.add(chunk.pos(x, row * 2));
            if (row < 7) path.add(chunk.pos(row % 2 == 0 ? 15 : 0, row * 2 + 1));
        }
        BlockPos source = chunk.pos(0, 15);
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                path.forEach(pos -> chunk.set(pos, CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState()));
                chunk.set(source, Blocks.TARGET.defaultBlockState());
                chunk.set(source, Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, 3));
                update(helper);
                path.forEach(pos -> helper.assertValueEqual(chunk.state(pos).getValue(CircuitWireBlock.POWER), 3, "power at " + pos));
                chunk.clear(source);
                update(helper);
                path.forEach(pos -> helper.assertValueEqual(chunk.state(pos).getValue(CircuitWireBlock.POWER), 0, "power at " + pos));
                chunk.clear(path.toArray(BlockPos[]::new));
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void wireSizeLimit(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 580);
        List<BlockPos> field = new ArrayList<>();
        for (int x = -8; x < 24; x++) {
            for (int z = -8; z < 24; z++) field.add(chunk.pos(0, 0).offset(x, 0, z));
        }
        BlockPos source = chunk.pos(0, 0).offset(24, 0, 0);
        BlockPos extra = chunk.pos(0, 0).offset(24, 0, 5);
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                field.forEach(pos -> chunk.set(pos, CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState()));
                update(helper);
                chunk.set(source, Blocks.REDSTONE_BLOCK.defaultBlockState());
                long start = System.nanoTime();
                WireNetworks.update(helper.getLevel());
                long millis = (System.nanoTime() - start) / 1_000_000;
                LogUtils.getLogger().info("WIRE COST: one change in a network of 1024 took {} ms", millis);
                assertField(helper, chunk, field, 15, "1024 wires");
                helper.assertTrue(millis < 250, "one change took " + millis + " ms");

                chunk.set(extra, CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState());
                update(helper);
                assertField(helper, chunk, field, 0, "1025 wires");
                chunk.clear(extra);
                update(helper);
                assertField(helper, chunk, field, 15, "1024 wires again");
                chunk.clear(source);
                chunk.clear(field.toArray(BlockPos[]::new));
            })
            .thenSucceed();
    }

    private static void assertField(GameTestHelper helper, ReloadedChunk chunk, List<BlockPos> field, int expected, String when) {
        field.forEach(pos -> helper.assertValueEqual(chunk.state(pos).getValue(CircuitWireBlock.POWER), expected, when + ", power at " + pos));
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void wireSurvivesReloading(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 640);
        BlockPos start = chunk.pos(12, 8);
        BlockPos source = start.east(6);
        BlockPos counter = start.west();
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                chunk.set(counter, CircuitsBlocks.COUNTER.get().defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
                for (int i = 0; i < 6; i++) chunk.set(start.east(i), CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState());
                chunk.set(source, Blocks.REDSTONE_BLOCK.defaultBlockState());
            })
            .thenIdle(5)
            .thenExecute(() -> helper.assertValueEqual(((CounterBE) chunk.blockEntity(counter)).getOutput(), 1, "count before unloading"))
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenIdle(10)
            .thenExecute(() -> {
                for (int i = 0; i < 6; i++) {
                    helper.assertValueEqual(chunk.state(start.east(i)).getValue(CircuitWireBlock.POWER), 15, "power after loading, wire " + i);
                }
                helper.assertValueEqual(((CounterBE) chunk.blockEntity(counter)).getOutput(), 1, "count after loading");
                chunk.clear(source);
            })
            .thenIdle(3)
            .thenExecute(() -> {
                helper.assertValueEqual(chunk.state(start).getValue(CircuitWireBlock.POWER), 0, "power without the source");
                for (int i = -1; i < 6; i++) chunk.clear(start.east(i));
            })
            .thenSucceed();
    }
}
