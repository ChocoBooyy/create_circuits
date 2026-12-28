package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.chip.ChipBE;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipDesign;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPackerItem;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPacking;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipSide;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChipGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;
    private static final Block WIRE = CircuitsBlocks.CIRCUIT_WIRE.get();

    private static CircuitBench bench(GameTestHelper helper, Direction facing) {
        return new CircuitBench(helper, CircuitsBlocks.CUSTOM_CHIP.get(), facing);
    }

    private static ItemStack withComponents(GameTestHelper helper) {
        ItemStack chip = ChipTests.nand(helper);
        chip.set(DataComponents.CUSTOM_NAME, Component.literal("My NAND"));
        return chip;
    }

    @GameTest(template = "platform")
    public static void savedNamesAreStable(GameTestHelper helper) {
        DeviceTests.checkSavedNames(helper, CircuitsBlocks.CUSTOM_CHIP, "custom_chip",
            Set.of("facing", "back", "left", "front", "right"), Set.of());
        ChipTests.place(helper, ChipTests.nand(helper), Direction.NORTH);
        helper.assertValueEqual(helper.getBlockEntity(CENTER).saveWithoutMetadata(helper.getLevel().registryAccess()).getAllKeys(),
            Set.of("Design", "Signals", "State"), "saved keys of a packed chip");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void packedCircuitWorksInEveryDirection(GameTestHelper helper) {
        ItemStack chip = ChipTests.nand(helper);
        helper.assertBlockPresent(CircuitsBlocks.AND_GATE.get(), new BlockPos(2, 1, 1));
        helper.assertBlockPresent(CircuitsBlocks.NOT_GATE.get(), new BlockPos(2, 1, 2));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            ChipTests.place(helper, chip, facing);
            CircuitBench bench = bench(helper, facing);
            helper.assertValueEqual(helper.getBlockState(CENTER).getValue(ChipBlock.FACING), facing, "facing");
            helper.assertValueEqual(bench.signalTo(bench.outputSide()), 15, "output without a signal");
            bench.power(bench.left(), 3);
            helper.assertValueEqual(bench.signalTo(bench.outputSide()), 15, "output with one signal");
            bench.power(bench.right(), 5);
            for (Direction side : Direction.values()) helper.assertValueEqual(bench.signalTo(side), 0, "signal to " + side);
            var state = helper.getBlockState(CENTER);
            helper.assertValueEqual(ChipBlock.SIDES.stream().map(state::getValue).toList(),
                List.of(ChipSide.NONE, ChipSide.INPUT_ON, ChipSide.OUTPUT_OFF, ChipSide.INPUT_ON), "sides");
            bench.power(bench.left(), 0);
            helper.assertValueEqual(bench.signalTo(bench.outputSide()), 15, "output with one signal off again");
        }
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void turningReadsTheNewInputs(GameTestHelper helper) {
        ChipTests.place(helper, ChipTests.nand(helper), Direction.NORTH);
        CircuitBench bench = bench(helper, Direction.NORTH);
        bench.power(Direction.EAST, 9);
        bench.power(Direction.WEST, 9);
        helper.assertValueEqual(bench.signalTo(Direction.SOUTH), 0, "before turning");
        helper.setBlock(CENTER, helper.getBlockState(CENTER).rotate(helper.getLevel(), helper.absolutePos(CENTER), Rotation.CLOCKWISE_90));
        helper.assertValueEqual(bench.signalTo(Direction.WEST), 15, "after turning");
        helper.assertValueEqual(bench.signalTo(Direction.SOUTH), 0, "at the old output");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void refusesWhatCannotBePacked(GameTestHelper helper) {
        ChipTests.clear(helper);
        BlockPos a = new BlockPos(1, 1, 1);
        BlockPos b = new BlockPos(3, 1, 3);
        helper.assertValueEqual(ChipTests.error(ChipTests.pack(helper, a, b)), "empty", "nothing there");
        for (Block other : List.of(Blocks.STONE, Blocks.REDSTONE_WIRE, Blocks.REPEATER, CircuitsBlocks.CUSTOM_CHIP.get())) {
            helper.setBlock(b, other);
            var result = ChipTests.pack(helper, a, b);
            helper.assertValueEqual(ChipTests.error(result), "cannot_pack", "result with " + other);
            helper.assertTrue(result.error().getString().contains(other.getName().getString())
                || result.error().toString().contains(other.getDescriptionId()), "no name in " + result.error());
        }
        helper.setBlock(b, Blocks.AIR);

        helper.setBlock(CENTER, WIRE);
        helper.assertValueEqual(ChipTests.error(ChipTests.pack(helper, a, b)), "no_connections", "a wire alone");
        for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(CENTER.relative(side), WIRE);
        helper.assertValueEqual(ChipTests.error(ChipTests.pack(helper, CENTER, CENTER)), "unclear", "wires only");

        helper.assertFalse(ChipPacking.fits(BlockPos.ZERO, new BlockPos(8, 0, 0)), "9 blocks fit");
        helper.assertTrue(ChipPacking.fits(BlockPos.ZERO, new BlockPos(-7, 0, 7)), "8 blocks do not fit");
        helper.assertFalse(ChipPacking.fits(BlockPos.ZERO, new BlockPos(0, 1, 0)), "two layers fit");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void refusesTwoSignalsOnOneSide(GameTestHelper helper) {
        ChipTests.clear(helper);
        BlockPos west = new BlockPos(1, 1, 2);
        BlockPos east = new BlockPos(3, 1, 2);
        for (BlockPos wire : List.of(west, east)) {
            helper.setBlock(wire, WIRE);
            helper.setBlock(wire.north(), Blocks.REDSTONE_BLOCK);
        }
        var result = ChipTests.pack(helper, west, east);
        helper.assertValueEqual(ChipTests.error(result), "conflict", "two wires");
        helper.assertTrue(result.error().toString().contains("side.back"), "the wrong side in " + result.error());
        helper.setBlock(CENTER, WIRE);
        ChipDesign design = ChipTests.pack(helper, west, east).design();
        helper.assertTrue(design != null && design.hasPort(Direction.NORTH) && !design.isOutput(Direction.NORTH), "one wire is refused");
        helper.setBlock(east.north(), Blocks.REDSTONE_LAMP);
        helper.assertValueEqual(ChipTests.error(ChipTests.pack(helper, west, east)), "conflict", "in and out on one side");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void wiresBecomeInputsOrOutputs(GameTestHelper helper) {
        ChipTests.clear(helper);
        helper.setBlock(CENTER, WIRE);
        helper.setBlock(CENTER.north(), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        helper.setBlock(CENTER.south(), Blocks.REDSTONE_LAMP);
        helper.setBlock(CENTER.east(), WIRE);
        helper.setBlock(CENTER.west(), Blocks.STONE);
        ChipDesign design = ChipTests.packed(helper, CENTER, CENTER).get(CircuitsComponents.CHIP_DESIGN.get());
        helper.assertTrue(design.hasPort(Direction.NORTH) && !design.isOutput(Direction.NORTH), "the lever is not an input");
        helper.assertTrue(design.isOutput(Direction.SOUTH), "the lamp is not an output");
        helper.assertTrue(design.isOutput(Direction.EAST), "the wire is not an output");
        helper.assertFalse(design.hasPort(Direction.WEST), "stone is a connection");

        helper.setBlock(CENTER.north(), Blocks.AIR);
        helper.setBlock(CENTER.south(), ChipTests.facing(CircuitsBlocks.NOT_GATE.get(), Direction.NORTH));
        design = ChipTests.packed(helper, CENTER, CENTER.south()).get(CircuitsComponents.CHIP_DESIGN.get());
        helper.assertFalse(design.isOutput(Direction.EAST), "the wire into the gate is not an input");
        helper.assertTrue(design.isOutput(Direction.SOUTH), "the gate has no output");
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper, GameType mode, ItemStack... inventory) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.gameMode.changeGameModeForPlayer(mode);
        player.getInventory().clearContent();
        player.setYRot(180);
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 2, 4.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, CircuitsBlocks.CHIP_PACKER.toStack());
        for (int i = 0; i < inventory.length; i++) player.getInventory().setItem(9 + i, inventory[i]);
        return player;
    }

    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos, boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        BlockPos absolute = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        player.setShiftKeyDown(false);
    }

    private static BlockPos corner(GameTestHelper helper, ServerPlayer player) {
        return ChipPackerItem.getCorner(player.getMainHandItem(), helper.getLevel());
    }

    private static List<ItemStack> packedIn(ServerPlayer player) {
        return player.getInventory().items.stream().filter(stack -> stack.has(CircuitsComponents.CHIP_DESIGN.get())).toList();
    }

    @GameTest(template = "platform")
    public static void packerFillsABlankChip(GameTestHelper helper) {
        ChipDesign expected = ChipTests.nand(helper).get(CircuitsComponents.CHIP_DESIGN.get());
        BlockPos first = new BlockPos(2, 1, 1);
        ItemStack blanks = CircuitsBlocks.CUSTOM_CHIP.toStack(3);
        blanks.set(DataComponents.CUSTOM_NAME, Component.literal("My NAND"));
        ServerPlayer player = player(helper, GameType.SURVIVAL, blanks);
        player.setYRot(0);

        click(helper, player, first, false);
        helper.assertValueEqual(corner(helper, player), helper.absolutePos(first), "first corner");
        click(helper, player, first, true);
        helper.assertTrue(corner(helper, player) == null, "sneaking did not clear the corner");

        click(helper, player, first, false);
        click(helper, player, new BlockPos(2, 0, 3), false);
        helper.assertTrue(corner(helper, player) == null, "the corner stayed after packing");
        List<ItemStack> packed = packedIn(player);
        helper.assertValueEqual(packed.size(), 1, "packed chips");
        ItemStack chip = packed.getFirst();
        helper.assertValueEqual(chip.getCount(), 1, "number of chips");
        helper.assertValueEqual(chip.getHoverName().getString(), "My NAND", "name");
        ChipDesign design = chip.get(CircuitsComponents.CHIP_DESIGN.get());
        helper.assertValueEqual(design.size(), expected.size(), "blocks inside");
        helper.assertValueEqual(design.facing(), Direction.NORTH, "side of the player");
        helper.assertValueEqual(player.getInventory().items.stream().filter(stack -> stack.is(CircuitsBlocks.CUSTOM_CHIP.asItem()))
            .mapToInt(ItemStack::getCount).sum(), 3, "chips in total");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void packerNeedsABlankChip(GameTestHelper helper) {
        ItemStack packed = ChipTests.nand(helper);
        BlockPos first = new BlockPos(2, 1, 1);
        ServerPlayer player = player(helper, GameType.SURVIVAL, packed);
        click(helper, player, first, false);
        click(helper, player, first.south(), false);
        helper.assertValueEqual(packedIn(player).size(), 1, "chips in survival mode, with a packed one only");
        helper.assertValueEqual(corner(helper, player), helper.absolutePos(first), "corner after the refusal");

        player = player(helper, GameType.CREATIVE);
        click(helper, player, first, false);
        click(helper, player, first.south(), false);
        helper.assertValueEqual(packedIn(player).size(), 1, "chips in creative mode");
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void packerStartsOverWhenTooFar(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL, CircuitsBlocks.CUSTOM_CHIP.toStack());
        ChipTests.clear(helper);
        BlockPos floor = new BlockPos(1, 0, 1);
        click(helper, player, floor, false);
        helper.setBlock(floor.above(), Blocks.STONE);
        click(helper, player, floor.above(), false);
        helper.assertValueEqual(corner(helper, player), helper.absolutePos(floor.above(2)), "new first corner");
        helper.assertTrue(packedIn(player).isEmpty(), "packed two layers");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void blankChipsCopyAPackedOne(GameTestHelper helper) {
        ItemStack packed = withComponents(helper);
        ItemStack blank = CircuitsBlocks.CUSTOM_CHIP.toStack();
        ItemStack copies = craft(helper, packed, blank, blank, ItemStack.EMPTY);
        helper.assertValueEqual(copies.getCount(), 3, "copies");
        helper.assertTrue(ItemStack.isSameItemSameComponents(copies, packed), "a copy is different");
        helper.assertTrue(craft(helper, packed, packed, blank, ItemStack.EMPTY).isEmpty(), "two packed chips");
        helper.assertTrue(craft(helper, packed, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY).isEmpty(), "only a packed chip");
        helper.assertTrue(craft(helper, blank, blank, ItemStack.EMPTY, ItemStack.EMPTY).isEmpty(), "only blank chips");
        helper.assertTrue(craft(helper, packed, blank, new ItemStack(Items.DIRT), ItemStack.EMPTY).isEmpty(), "with dirt");
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... grid) {
        var level = helper.getLevel();
        CraftingInput input = CraftingInput.of(2, 2, List.of(grid));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
            .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "platform")
    public static void minedChipsKeepTheCircuit(GameTestHelper helper) {
        ItemStack chip = withComponents(helper);
        ChipTests.place(helper, chip, Direction.EAST);
        BlockPos pos = helper.absolutePos(CENTER);
        helper.assertValueEqual(((ChipBE) helper.getBlockEntity(CENTER)).getName().getString(), "My NAND", "name of the block");
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        ItemStack picked = helper.getBlockState(CENTER).getCloneItemStack(
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false), helper.getLevel(), pos, player);
        helper.assertTrue(ItemStack.isSameItemSameComponents(picked, chip), "picked " + picked.getComponentsPatch());

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
        helper.assertTrue(player.gameMode.destroyBlock(pos), "not mined");
        List<ItemEntity> drops = helper.getEntities(EntityType.ITEM);
        helper.assertValueEqual(drops.size(), 1, "drops");
        helper.assertTrue(ItemStack.isSameItemSameComponents(drops.getFirst().getItem(), chip), "dropped " + drops.getFirst().getItem().getComponentsPatch());
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void itemsAreSavedAndSent(GameTestHelper helper) {
        ItemStack chip = withComponents(helper);
        var registries = helper.getLevel().registryAccess();
        ItemStack loaded = ItemStack.parse(registries, chip.save(registries)).orElseThrow();
        helper.assertTrue(ItemStack.isSameItemSameComponents(loaded, chip), "different after saving");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        ItemStack.STREAM_CODEC.encode(buffer, chip);
        helper.assertTrue(ItemStack.isSameItemSameComponents(ItemStack.STREAM_CODEC.decode(buffer), chip), "different after sending");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void valuesSurviveReloading(GameTestHelper helper) {
        ItemStack chip = ChipTests.single(helper, CircuitsBlocks.COUNTER.get());
        DeviceTests.checkReload(helper, 1300, Blocks.AIR.defaultBlockState(), (chunk, pos) -> {
            ChipTests.place(helper.getLevel(), pos, chip, Direction.NORTH);
            for (int i = 0; i < 3; i++) pulse(chunk, pos.east());
            helper.assertValueEqual(((ChipBE) chunk.blockEntity(pos)).getOutput(), 3, "output before");
        }, (chunk, pos) -> {
            helper.assertValueEqual(((ChipBE) chunk.blockEntity(pos)).getOutput(), 3, "output after loading");
            pulse(chunk, pos.east());
            helper.assertValueEqual(((ChipBE) chunk.blockEntity(pos)).getOutput(), 4, "output after another pulse");
        });
    }

    private static void pulse(ReloadedChunk chunk, BlockPos pos) {
        chunk.set(pos, Blocks.REDSTONE_BLOCK.defaultBlockState());
        chunk.set(pos, Blocks.AIR.defaultBlockState());
    }

    private static void checkDelayAfterReloading(GameTestHelper helper, int offset, int wait) {
        ItemStack chip = ChipTests.single(helper, CircuitsBlocks.DELAY.get());
        ReloadedChunk chunk = new ReloadedChunk(helper, offset);
        BlockPos pos = chunk.pos(8, 8);
        BlockPos real = pos.east(3);
        List<Integer> outputs = new ArrayList<>();
        List<Integer> expected = new ArrayList<>();
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                ChipTests.place(helper.getLevel(), pos, chip, Direction.NORTH);
                chunk.set(real, ChipTests.facing(CircuitsBlocks.DELAY.get(), Direction.NORTH));
            })
            .thenIdle(3)
            .thenExecute(() -> powerBoth(chunk, pos, real, Blocks.REDSTONE_BLOCK))
            .thenIdle(wait)
            .thenExecute(() -> powerBoth(chunk, pos, real, Blocks.AIR))
            .thenIdle(1)
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(() -> {
                helper.assertTrue(helper.getLevel().isLoaded(pos), "chunk is not loaded yet");
                expected.add(chunk.output(real));
                outputs.add(((ChipBE) chunk.blockEntity(pos)).getOutput());
                helper.assertTrue(helper.getLevel().isPositionEntityTicking(pos) && expected.contains(15) && expected.getLast() == 0, "not off again yet");
            })
            .thenExecute(() -> helper.assertValueEqual(outputs, expected, "outputs since the chunk was loaded"))
            .thenExecute(() -> chunk.clear(pos, real))
            .thenSucceed();
    }

    private static void powerBoth(ReloadedChunk chunk, BlockPos chip, BlockPos real, Block source) {
        chunk.set(chip.north(), source.defaultBlockState());
        chunk.set(real.north(), source.defaultBlockState());
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void delayGoesOnAfterReloading(GameTestHelper helper) {
        checkDelayAfterReloading(helper, 1360, 5);
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void shortRestOfADelayAfterReloading(GameTestHelper helper) {
        checkDelayAfterReloading(helper, 1660, 17);
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void longRestOfADelayAfterReloading(GameTestHelper helper) {
        checkDelayAfterReloading(helper, 1720, 1);
    }

    /** The game runs scheduled ticks before onLoad. */
    @GameTest(template = "platform", timeoutTicks = 400)
    public static void ticksRightAfterLoading(GameTestHelper helper) {
        ItemStack chip = ChipTests.single(helper, CircuitsBlocks.DELAY.get());
        BlockPos pos = new BlockPos(1, 1, 2);
        BlockPos real = new BlockPos(3, 1, 2);
        var sequence = helper.startSequence();
        for (int rest : new int[] {1, 2, 5}) {
            sequence
                .thenExecute(() -> {
                    ChipTests.clear(helper);
                    ChipTests.place(helper.getLevel(), helper.absolutePos(pos), chip, Direction.NORTH);
                    helper.setBlock(real, ChipTests.facing(CircuitsBlocks.DELAY.get(), Direction.NORTH));
                    helper.setBlock(pos.north(), Blocks.REDSTONE_BLOCK);
                    helper.setBlock(real.north(), Blocks.REDSTONE_BLOCK);
                })
                .thenIdle(DelayBE.DEFAULT_DELAY - rest)
                .thenExecute(() -> {
                    loadAgain(helper, pos, rest);
                    loadAgain(helper, real, rest);
                });
            for (int i = 1; i <= 8; i++) {
                int tick = i;
                sequence.thenIdle(1).thenExecute(() -> {
                    String when = tick + " ticks after loading, with " + rest + " to go";
                    helper.assertValueEqual(helper.getBlockState(real).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(real)),
                        tick < rest ? 0 : 15, "real delay " + when);
                    helper.assertValueEqual(((ChipBE) helper.getBlockEntity(pos)).getOutput(), tick < rest ? 0 : 15, "chip " + when);
                });
            }
        }
        sequence.thenSucceed();
    }

    private static void loadAgain(GameTestHelper helper, BlockPos relative, int rest) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(relative);
        var state = level.getBlockState(pos);
        var saved = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
        level.getBlockTicks().clearArea(new BoundingBox(pos));
        level.removeBlockEntity(pos);
        level.getChunkAt(pos).addAndRegisterBlockEntity(BlockEntity.loadStatic(pos, state, saved, level.registryAccess()));
        level.scheduleTick(pos, state.getBlock(), rest);
    }

    @GameTest(template = "platform", timeoutTicks = 100)
    public static void drivesWiresAndBlocks(GameTestHelper helper) {
        ItemStack chip = ChipTests.nand(helper);
        helper.startSequence()
            .thenExecute(() -> {
                ChipTests.place(helper, chip, Direction.NORTH);
                helper.setBlock(CENTER.south(2), Blocks.REDSTONE_LAMP);
                helper.setBlock(CENTER.south(), Blocks.STONE);
            })
            .thenIdle(5)
            .thenExecute(() -> helper.assertBlockProperty(CENTER.south(2), BlockStateProperties.LIT, true))
            .thenExecute(() -> {
                CircuitBench bench = bench(helper, Direction.NORTH);
                bench.power(Direction.EAST, 15);
                bench.power(Direction.WEST, 15);
            })
            .thenIdle(6)
            .thenExecute(() -> helper.assertBlockProperty(CENTER.south(2), BlockStateProperties.LIT, false))
            .thenExecute(() -> {
                helper.setBlock(CENTER.south(), WIRE);
                helper.setBlock(CENTER.west(), Blocks.AIR);
            })
            .thenIdle(3)
            .thenExecute(() -> helper.assertBlockProperty(CENTER.south(), BlockStateProperties.POWER, 15))
            .thenSucceed();
    }

    @GameTest(template = "platform")
    public static void randomizerPicksOnEveryPulse(GameTestHelper helper) {
        ChipTests.place(helper, ChipTests.single(helper, CircuitsBlocks.RANDOMIZER.get()), Direction.NORTH);
        CircuitBench bench = bench(helper, Direction.NORTH);
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            bench.power(Direction.NORTH, 15);
            int value = bench.signalTo(Direction.SOUTH);
            seen.add(value);
            bench.power(Direction.NORTH, 0);
            helper.assertValueEqual(bench.signalTo(Direction.SOUTH), value, "value after the pulse");
        }
        helper.assertTrue(seen.size() > 8, "only " + seen);
        helper.succeed();
    }
}
