package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.tools.GoggleLines;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.content.blocks.base.SyncedBlockEntity;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateToolGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;

    static FakePlayer wrench(GameTestHelper helper, BlockPos pos, Direction face, boolean sneaking) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        player.setShiftKeyDown(sneaking);
        BlockPos absolute = helper.absolutePos(pos);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false)));
        player.setShiftKeyDown(false);
        return player;
    }

    @GameTest(template = "platform", timeoutTicks = 400)
    public static void wrenchRotatesAndReadsTheNewInputs(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (var circuit : CircuitBench.gates()) {
            Block block = circuit.get();
            boolean latch = circuit == CircuitsBlocks.SR_LATCH;
            CircuitBench before = new CircuitBench(helper, block, Direction.NORTH);
            CircuitBench after = new CircuitBench(helper, block, Direction.EAST);
            Direction input = circuit == CircuitsBlocks.NOT_GATE ? Direction.EAST : after.left();
            sequence
                .thenExecute(() -> {
                    CircuitBench.place(helper, block, Direction.NORTH);
                    before.power(input, 9);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    int output = latch ? 0 : ((AbstractSignalBlock) block).compute(0, 0);
                    before.assertOutput(output, "a signal where it does not read");
                    wrench(helper, CENTER, Direction.UP, false);
                    helper.assertBlockProperty(CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
                })
                .thenIdle(latch ? 3 : 0)
                .thenExecute(() -> after.assertOutput(
                    latch ? 15 : ((AbstractSignalBlock) block).compute(9, 0), "9 on its input after turning"))
                .thenExecute(() -> {
                    wrench(helper, CENTER, Direction.WEST, false);
                    helper.assertBlockProperty(CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "platform")
    public static void sneakingWithAWrenchPicksUp(GameTestHelper helper) {
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            CircuitBench.place(helper, circuit.get(), Direction.NORTH);
            FakePlayer player = wrench(helper, CENTER, Direction.UP, true);
            helper.assertBlockPresent(Blocks.AIR, CENTER);
            helper.assertValueEqual(player.getInventory().countItem(circuit.asItem()), 1, "picked up " + circuit.getId());
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void gogglesShowInputsOutputAndFormula(GameTestHelper helper) {
        record Case(Block circuit, int left, int right, List<String> lines) {}
        List<Case> cases = List.of(
            new Case(CircuitsBlocks.ADDER.get(), 7, 5, List.of("Adder", "Left input: 7", "Right input: 5", "Output: 12", "7 + 5 = 12")),
            new Case(CircuitsBlocks.ADDER.get(), 9, 9, List.of("Adder", "Left input: 9", "Right input: 9", "Output: 15", "9 + 9 = 18, capped at 15")),
            new Case(CircuitsBlocks.SUBTRACTOR.get(), 3, 7, List.of("Subtractor", "Left input: 3", "Right input: 7", "Output: 0", "3 - 7 = -4, raised to 0")),
            new Case(CircuitsBlocks.MULTIPLIER.get(), 3, 4, List.of("Multiplier", "Left input: 3", "Right input: 4", "Output: 12", "3 × 4 = 12")),
            new Case(CircuitsBlocks.MAX.get(), 3, 4, List.of("Max", "Left input: 3", "Right input: 4", "Output: 4", "max(3, 4) = 4")),
            new Case(CircuitsBlocks.AND_GATE.get(), 3, 0, List.of("AND Gate", "Left input: 3", "Right input: 0", "Output: 0", "On AND Off = Off")),
            new Case(CircuitsBlocks.XNOR_GATE.get(), 0, 0, List.of("XNOR Gate", "Left input: 0", "Right input: 0", "Output: 15", "Off XNOR Off = On")),
            new Case(CircuitsBlocks.NOT_GATE.get(), 0, 0, List.of("NOT Gate", "Input: 0", "Output: 15", "NOT Off = On")),
            new Case(CircuitsBlocks.SR_LATCH.get(), 8, 0, List.of("SR Latch", "Set (left): 8", "Reset (right): 0", "Stored: On", "Output: 15", "Set: turned on")),
            new Case(CircuitsBlocks.SR_LATCH.get(), 0, 2, List.of("SR Latch", "Set (left): 0", "Reset (right): 2", "Stored: Off", "Output: 0", "Reset: turned off")));

        var sequence = helper.startSequence();
        for (Case test : cases) {
            sequence
                .thenExecute(() -> {
                    CircuitBench bench = CircuitBench.place(helper, test.circuit(), Direction.NORTH);
                    bench.power(bench.left(), test.left());
                    bench.power(bench.right(), test.right());
                })
                .thenIdle(3)
                .thenExecute(() -> helper.assertValueEqual(goggles(helper), test.lines(), "goggle text"));
        }
        sequence
            .thenExecute(() -> CircuitsBlocks.getAllBlocks().forEach(circuit -> {
                CircuitBench.place(helper, circuit.get(), Direction.NORTH);
                goggles(helper).forEach(line -> helper.assertFalse(line.contains("create_circuits."), "no text for " + line));
            }))
            .thenSucceed();
    }

    /** Built from the data the server sends, like on a client. */
    static List<String> goggles(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        SyncedBlockEntity server = helper.getBlockEntity(CENTER);
        SyncedBlockEntity client = (SyncedBlockEntity) server.getType().create(server.getBlockPos(), server.getBlockState());
        client.handleUpdateTag(server.getUpdateTag(registries), registries);
        return ((GoggleLines) client).getGoggleLines().stream().map(Component::getString).toList();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void displayLinksReadTheOutput(GameTestHelper helper) {
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            CircuitBench.place(helper, circuit.get(), Direction.NORTH);
            helper.assertTrue(DisplaySource.getAll(helper.getLevel(), helper.absolutePos(CENTER)).stream()
                .anyMatch(source -> source == DisplaySource.get(CreateCircuits.asResource("circuit_output"))),
                "no display source for " + circuit.getId());
        }
        BlockPos sign = new BlockPos(0, 1, 0);
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.ADDER.get(), Direction.NORTH);
        bench.power(bench.left(), 7);
        bench.power(bench.right(), 5);
        helper.setBlock(sign, Blocks.OAK_SIGN);
        helper.setBlock(CENTER.above(), AllBlocks.DISPLAY_LINK.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.startSequence()
            .thenIdle(2)
            .thenExecute(() -> {
                DisplayLinkBlockEntity link = helper.getBlockEntity(CENTER.above());
                link.target(helper.absolutePos(sign));
                link.activeSource = DisplaySource.get(CreateCircuits.asResource("circuit_output"));
                link.updateGatheredData();
            })
            .thenWaitUntil(() -> assertSign(helper, sign, "12"))
            .thenExecute(() -> bench.power(bench.right(), 1))
            .thenIdle(25)
            .thenExecute(() -> assertSign(helper, sign, "8"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 400)
    public static void displayLinksReadTheValueCircuits(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (var circuit : List.of(CircuitsBlocks.CONSTANT, CircuitsBlocks.DIVIDER, CircuitsBlocks.RANDOMIZER)) {
            sequence.thenExecute(() -> {
                    CircuitBench bench = CircuitBench.place(helper, circuit.get(), Direction.NORTH);
                    bench.power(bench.left(), 13);
                    bench.power(bench.right(), 4);
                    bench.power(Direction.NORTH, 15);
                    BlockPos sign = new BlockPos(0, 1, 0);
                    helper.setBlock(sign, Blocks.AIR);
                    helper.setBlock(sign, Blocks.OAK_SIGN);
                    helper.setBlock(CENTER.above(), Blocks.AIR);
                    helper.setBlock(CENTER.above(), AllBlocks.DISPLAY_LINK.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    DisplayLinkBlockEntity link = helper.getBlockEntity(CENTER.above());
                    link.target(helper.absolutePos(new BlockPos(0, 1, 0)));
                    link.activeSource = DisplaySource.get(CreateCircuits.asResource("circuit_output"));
                    link.updateGatheredData();
                })
                .thenWaitUntil(() -> {
                    int output = new CircuitBench(helper, circuit.get(), Direction.NORTH).signalTo(Direction.SOUTH);
                    if (circuit == CircuitsBlocks.CONSTANT) helper.assertValueEqual(output, 15, "constant");
                    if (circuit == CircuitsBlocks.DIVIDER) helper.assertValueEqual(output, 3, "13 / 4");
                    assertSign(helper, new BlockPos(0, 1, 0), Integer.toString(output));
                });
        }
        sequence.thenSucceed();
    }

    private static void assertSign(GameTestHelper helper, BlockPos pos, String expected) {
        SignBlockEntity sign = helper.getBlockEntity(pos);
        helper.assertValueEqual(sign.getFrontText().getMessage(0, false).getString(), expected, "text on the sign");
    }
}
