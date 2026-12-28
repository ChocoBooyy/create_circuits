package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.chip.ChipDesign;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPacking;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ChipTests {

    private ChipTests() {}

    public static BlockState facing(Block circuit, Direction facing) {
        return circuit.defaultBlockState().trySetValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    public static void clear(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(4, 1, 4))) {
            helper.setBlock(pos.below(), Blocks.SMOOTH_STONE);
            helper.setBlock(pos, Blocks.AIR);
        }
    }

    public static ChipPacking.Result pack(GameTestHelper helper, BlockPos first, BlockPos second) {
        return ChipPacking.pack(helper.getLevel(), helper.absolutePos(first), helper.absolutePos(second), Direction.NORTH);
    }

    public static ItemStack packed(GameTestHelper helper, BlockPos first, BlockPos second) {
        ChipPacking.Result result = pack(helper, first, second);
        helper.assertTrue(result.design() != null, "not packed: " + result.error());
        return withDesign(result.design());
    }

    public static ItemStack withDesign(ChipDesign design) {
        ItemStack chip = CircuitsBlocks.CUSTOM_CHIP.toStack();
        chip.set(CircuitsComponents.CHIP_DESIGN.get(), design);
        return chip;
    }

    public static String error(ChipPacking.Result result) {
        if (result.error() == null) return "packed";
        String key = ((TranslatableContents) result.error().getContents()).getKey();
        return key.substring(key.lastIndexOf('.') + 1);
    }

    public static void place(Level level, BlockPos pos, ItemStack chip, Direction facing) {
        ((BlockItem) chip.getItem()).place(new DirectionalPlaceContext(level, pos, facing.getOpposite(), chip.copy(), Direction.UP));
    }

    public static void place(GameTestHelper helper, ItemStack chip, Direction facing) {
        clear(helper);
        place(helper.getLevel(), helper.absolutePos(CircuitBench.CENTER), chip, facing);
        helper.assertBlockPresent(CircuitsBlocks.CUSTOM_CHIP.get(), CircuitBench.CENTER);
    }

    public static ItemStack nand(GameTestHelper helper) {
        clear(helper);
        BlockPos and = new BlockPos(2, 1, 1);
        helper.setBlock(and, facing(CircuitsBlocks.AND_GATE.get(), Direction.NORTH));
        helper.setBlock(and.south(), facing(CircuitsBlocks.NOT_GATE.get(), Direction.NORTH));
        helper.setBlock(and.east(), Blocks.TARGET);
        helper.setBlock(and.west(), Blocks.TARGET);
        return packed(helper, and, and.south());
    }

    public static ItemStack single(GameTestHelper helper, Block circuit) {
        clear(helper);
        CircuitBench bench = CircuitBench.place(helper, circuit, Direction.NORTH);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side != bench.outputSide()) bench.power(side, 0);
        }
        return packed(helper, CircuitBench.CENTER, CircuitBench.CENTER);
    }
}
