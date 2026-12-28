package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.BearingBlock;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.utility.BlockHelper;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBE;
import dev.chocoboy.create_circuits.gametest.ChipTests;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChipWithCreateGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;

    private static int output(GameTestHelper helper, BlockPos pos) {
        return ((ChipBE) helper.getLevel().getBlockEntity(helper.absolutePos(pos))).getOutput();
    }

    @GameTest(template = "platform")
    public static void blocksThatNeedCreateAreRefused(GameTestHelper helper) {
        for (var block : List.of(CreateCircuitsBlocks.KINETIC_THRESHOLD, CreateCircuitsBlocks.LOGIC_CLUTCH)) {
            helper.setBlock(CENTER, Blocks.AIR);
            helper.setBlock(CENTER, block.get());
            var result = ChipTests.pack(helper, CENTER, CENTER);
            helper.assertValueEqual(ChipTests.error(result), "cannot_pack", "result with " + block.getId());
            helper.assertTrue(result.error().toString().contains(block.get().getDescriptionId()), "no name in " + result.error());
        }
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void gogglesAndWrench(GameTestHelper helper) {
        ItemStack chip = ChipTests.nand(helper);
        chip.set(DataComponents.CUSTOM_NAME, Component.literal("My NAND"));
        ChipTests.place(helper, chip, Direction.NORTH);
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.CUSTOM_CHIP.get(), Direction.NORTH);
        bench.power(bench.left(), 7);
        helper.assertValueEqual(CreateToolGameTests.goggles(helper),
            List.of("My NAND", "Input left: 7", "Input right: 0", "Output front: 15", "2 blocks inside"), "goggle text");

        CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
        helper.assertBlockProperty(CENTER, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        helper.assertValueEqual(bench.signalTo(Direction.WEST), 15, "output after turning");
        helper.assertValueEqual(CreateToolGameTests.goggles(helper).get(1), "Input left: 0", "input after turning");

        var player = CreateToolGameTests.wrench(helper, CENTER, Direction.UP, true);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertTrue(player.getInventory().items.stream().anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, chip)),
            "the wrench did not keep the circuit");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void schematicsAndContraptionsKeepTheCircuit(GameTestHelper helper) {
        ItemStack chip = ChipTests.single(helper, CircuitsBlocks.COUNTER.get());
        ChipTests.clear(helper);
        BlockPos bearingPos = new BlockPos(2, 1, 2);
        BlockPos pos = bearingPos.above();
        BlockPos copy = new BlockPos(4, 3, 2);
        helper.startSequence()
            .thenExecute(() -> {
                helper.setBlock(bearingPos, AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BearingBlock.FACING, Direction.UP));
                ChipTests.place(helper.getLevel(), helper.absolutePos(pos), chip, Direction.NORTH);
                for (int i = 0; i < 3; i++) pulse(helper, pos.east());
                helper.assertValueEqual(output(helper, pos), 3, "output before moving");

                var level = helper.getLevel();
                BlockState state = helper.getBlockState(pos);
                BlockEntity be = level.getBlockEntity(helper.absolutePos(pos));
                BlockHelper.placeSchematicBlock(level, state, helper.absolutePos(copy), ItemStack.EMPTY,
                    BlockHelper.prepareBlockEntityData(level, state, be));
                var required = ItemRequirement.of(state, be).getRequiredItems();
                helper.assertTrue(required.size() == 1 && required.getFirst().stack.is(CircuitsBlocks.CUSTOM_CHIP.asItem()), "costs " + required);

                MechanicalBearingBlockEntity bearing = helper.getBlockEntity(bearingPos);
                bearing.assemble();
                helper.assertBlockPresent(Blocks.AIR, pos);
                bearing.disassemble();
            })
            .thenIdle(3)
            .thenExecute(() -> {
                for (BlockPos chipPos : List.of(pos, copy)) {
                    helper.assertValueEqual(output(helper, chipPos), 3, "output afterwards at " + chipPos);
                    pulse(helper, chipPos.east());
                    helper.assertValueEqual(output(helper, chipPos), 4, "output after another pulse at " + chipPos);
                }
            })
            .thenSucceed();
    }

    private static void pulse(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.REDSTONE_BLOCK);
        helper.setBlock(pos, Blocks.AIR);
    }
}
