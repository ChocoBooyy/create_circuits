package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.memory.latch.SRLatchBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import java.util.stream.Collectors;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CircuitGameTests {

    private static final String PLATFORM = "platform";
    private static final List<String> IDS = List.of("and_gate", "or_gate", "not_gate", "nand_gate", "nor_gate",
        "xor_gate", "xnor_gate", "adder", "subtractor", "multiplier", "max", "min", "sr_latch");

    /** These are saved in worlds and must never change. */
    @GameTest(template = PLATFORM)
    public static void savedNamesAreStable(GameTestHelper helper) {
        for (String path : IDS) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("create_circuits", path);
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "missing block " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "missing item " + id);
            helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id), "missing block entity type " + id);
            Set<String> properties = BuiltInRegistries.BLOCK.get(id).getStateDefinition().getProperties().stream()
                .map(Property::getName).collect(Collectors.toSet());
            helper.assertValueEqual(properties, path.equals("sr_latch")
                ? Set.of("facing", "input_a", "input_b", "active")
                : Set.of("facing", "input_a", "input_b"), "properties of " + id);
        }
        helper.assertValueEqual(CircuitsBlocks.getAllBlocks().size(), IDS.size(), "number of circuits");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void savedOutputLoadsAndSyncs(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        for (String path : IDS) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("create_circuits", path);
            CompoundTag saved = new CompoundTag();
            saved.putString("id", id.toString());
            saved.putInt("Output", 7);
            BlockEntity loaded = BlockEntity.loadStatic(BlockPos.ZERO,
                BuiltInRegistries.BLOCK.get(id).defaultBlockState(), saved, registries);
            helper.assertTrue(loaded != null, id + " did not load");
            helper.assertValueEqual(loaded.saveWithId(registries), saved, "saved data of " + id);
            helper.assertValueEqual(loaded.getUpdateTag(registries).getInt("Output"), 7, "synced output of " + id);
            loaded.setLevel(helper.getLevel());
            helper.assertTrue(loaded.getUpdatePacket() != null, id + " has no update packet");
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void andGate(GameTestHelper helper) {
        checkLogic(helper, CircuitsBlocks.AND_GATE.get(), 0, 0, 0, 15);
    }

    @GameTest(template = PLATFORM)
    public static void orGate(GameTestHelper helper) {
        checkLogic(helper, CircuitsBlocks.OR_GATE.get(), 0, 15, 15, 15);
    }

    @GameTest(template = PLATFORM)
    public static void nandGate(GameTestHelper helper) {
        checkLogic(helper, CircuitsBlocks.NAND_GATE.get(), 15, 15, 15, 0);
    }

    @GameTest(template = PLATFORM)
    public static void norGate(GameTestHelper helper) {
        checkLogic(helper, CircuitsBlocks.NOR_GATE.get(), 15, 0, 0, 0);
    }

    @GameTest(template = PLATFORM)
    public static void xorGate(GameTestHelper helper) {
        checkLogic(helper, CircuitsBlocks.XOR_GATE.get(), 0, 15, 15, 0);
    }

    @GameTest(template = PLATFORM)
    public static void xnorGate(GameTestHelper helper) {
        checkLogic(helper, CircuitsBlocks.XNOR_GATE.get(), 15, 0, 0, 15);
    }

    @GameTest(template = PLATFORM)
    public static void notGate(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.NOT_GATE.get(), facing);
            bench.assertOutput(15, "no input");
            bench.power(bench.outputSide(), 1);
            bench.assertOutput(0, "a signal on the output side");
            bench.power(bench.outputSide(), 0);
            bench.power(facing, 15);
            bench.assertOutput(15, "a signal on the side opposite the output");
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void adder(GameTestHelper helper) {
        checkArithmetic(helper, CircuitsBlocks.ADDER.get(), (a, b) -> a + b > 15 ? 15 : a + b);
    }

    @GameTest(template = PLATFORM)
    public static void subtractor(GameTestHelper helper) {
        checkArithmetic(helper, CircuitsBlocks.SUBTRACTOR.get(), (a, b) -> a > b ? a - b : 0);
    }

    @GameTest(template = PLATFORM)
    public static void multiplier(GameTestHelper helper) {
        checkArithmetic(helper, CircuitsBlocks.MULTIPLIER.get(), (a, b) -> a * b > 15 ? 15 : a * b);
    }

    @GameTest(template = PLATFORM)
    public static void max(GameTestHelper helper) {
        checkArithmetic(helper, CircuitsBlocks.MAX.get(), (a, b) -> a > b ? a : b);
    }

    @GameTest(template = PLATFORM)
    public static void min(GameTestHelper helper) {
        checkArithmetic(helper, CircuitsBlocks.MIN.get(), (a, b) -> a < b ? a : b);
    }

    @GameTest(template = PLATFORM)
    public static void latch(GameTestHelper helper) {
        CircuitBench bench = CircuitBench.place(helper, CircuitsBlocks.SR_LATCH.get(), Direction.NORTH);
        helper.startSequence()
            .thenIdle(3).thenExecute(() -> assertLatch(helper, bench, 0, "nothing yet"))
            .thenExecute(() -> bench.power(bench.left(), 4))
            .thenIdle(3).thenExecute(() -> assertLatch(helper, bench, 15, "set powered"))
            .thenExecute(() -> bench.power(bench.left(), 0))
            .thenIdle(3).thenExecute(() -> assertLatch(helper, bench, 15, "set released"))
            .thenExecute(() -> bench.power(bench.right(), 4))
            .thenIdle(3).thenExecute(() -> assertLatch(helper, bench, 0, "reset powered"))
            .thenExecute(() -> bench.power(bench.right(), 0))
            .thenIdle(3).thenExecute(() -> assertLatch(helper, bench, 0, "reset released"))
            .thenExecute(() -> bench.power(bench.left(), 15))
            .thenIdle(3).thenExecute(() -> bench.power(bench.right(), 15))
            .thenIdle(3).thenExecute(() -> assertLatch(helper, bench, 0, "both powered"))
            .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void pickaxeDropsCircuits(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(CircuitBench.CENTER.above(2).getCenter()));
        BlockPos pos = helper.absolutePos(CircuitBench.CENTER);
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            for (ItemStack tool : List.of(new ItemStack(Items.WOODEN_PICKAXE), ItemStack.EMPTY)) {
                helper.killAllEntitiesOfClass(ItemEntity.class);
                helper.setBlock(CircuitBench.CENTER, circuit.get());
                player.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
                helper.assertTrue(player.gameMode.destroyBlock(pos), "could not break " + circuit.getId());
                int dropped = helper.getEntities(EntityType.ITEM).stream()
                    .filter(item -> item.getItem().is(circuit.asItem())).mapToInt(item -> item.getItem().getCount()).sum();
                helper.assertValueEqual(dropped, tool.isEmpty() ? 0 : 1,
                    circuit.getId() + " dropped by " + (tool.isEmpty() ? "hand" : "wooden pickaxe"));
            }
        }
        helper.succeed();
    }

    private static void assertLatch(GameTestHelper helper, CircuitBench bench, int expected, String when) {
        bench.assertOutput(expected, when);
        helper.assertBlockProperty(CircuitBench.CENTER, SRLatchBlock.ACTIVE, expected > 0);
    }

    /** No input, right only, left only, both. */
    private static void checkLogic(GameTestHelper helper, Block block, int none, int right, int left, int both) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            CircuitBench bench = CircuitBench.place(helper, block, facing);
            bench.assertOutput(none, "no input");
            bench.power(bench.right(), 1);
            bench.assertOutput(right, "right input");
            bench.power(bench.left(), 1);
            bench.assertOutput(both, "both inputs");
            bench.power(bench.right(), 0);
            bench.assertOutput(left, "left input");
        }
        helper.succeed();
    }

    private static void checkArithmetic(GameTestHelper helper, Block block, IntBinaryOperator expected) {
        CircuitBench bench = CircuitBench.place(helper, block, Direction.EAST);
        for (int a = 0; a <= 15; a++) {
            bench.power(bench.left(), a);
            for (int b = 0; b <= 15; b++) {
                bench.power(bench.right(), b);
                bench.assertOutput(expected.applyAsInt(a, b), a + " and " + b);
            }
        }
        helper.succeed();
    }
}
