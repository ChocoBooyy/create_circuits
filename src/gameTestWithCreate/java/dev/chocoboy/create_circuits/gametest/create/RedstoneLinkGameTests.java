package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.chocoboy.create_circuits.gametest.ChipTests;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.LoopGameTests;
import dev.chocoboy.create_circuits.gametest.UpdateCounter;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class RedstoneLinkGameTests {

    private static final int GATES = 5;
    private static final int LAYERS = 3;

    /** A signal near the corner would trigger the structure block. */
    private static BlockPos gate(int x, int layer) {
        return new BlockPos(x, 1 + 3 * layer, 3);
    }

    private static void setFloor(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos.below(), Blocks.SMOOTH_STONE);
        helper.setBlock(pos, block);
    }

    private static void placeLink(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.SMOOTH_STONE);
        helper.setBlock(pos, AllBlocks.REDSTONE_LINK.getDefaultState().setValue(RedstoneLinkBlock.FACING, Direction.UP));
    }

    private static boolean isPowered(GameTestHelper helper, BlockPos link) {
        return helper.getBlockState(link).getValue(RedstoneLinkBlock.POWERED);
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void notGatesBetweenLinks(GameTestHelper helper) {
        check(helper, CircuitsBlocks.NOT_GATE.get(), () -> {
            for (int layer = 0; layer < LAYERS; layer++) {
                for (int x = 0; x < GATES; x++) {
                    BlockPos transmitter = gate(x, layer).south();
                    helper.assertTrue(!isPowered(helper, transmitter), "the transmitter behind gate " + x + " stays on");
                }
            }
        });
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void xorGatesBetweenLinks(GameTestHelper helper) {
        check(helper, CircuitsBlocks.XOR_GATE.get(), () -> {});
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void linkBehindASolidBlock(GameTestHelper helper) {
        ChipTests.clear(helper);
        helper.setBlock(gate(2, 0), ChipTests.facing(CircuitsBlocks.NOT_GATE.get(), Direction.NORTH));
        checkLinkBehindASolidBlock(helper);
    }

    @GameTest(template = "platform", batch = LoopGameTests.BATCH, timeoutTicks = 200)
    public static void linkBehindASolidBlockAtAChip(GameTestHelper helper) {
        ItemStack chip = ChipTests.single(helper, CircuitsBlocks.NOT_GATE.get());
        ChipTests.clear(helper);
        ChipTests.place(helper.getLevel(), helper.absolutePos(gate(2, 0)), chip, Direction.NORTH);
        checkLinkBehindASolidBlock(helper);
    }

    private static void checkLinkBehindASolidBlock(GameTestHelper helper) {
        BlockPos solid = gate(2, 0).south();
        BlockPos link = solid.above();
        BlockPos input = gate(2, 0).north();
        helper.setBlock(solid, Blocks.STONE);
        helper.setBlock(link, AllBlocks.REDSTONE_LINK.getDefaultState().setValue(RedstoneLinkBlock.FACING, Direction.UP));
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.assertTrue(isPowered(helper, link), "link is off at the start"))
            .thenExecute(() -> helper.setBlock(input, Blocks.REDSTONE_BLOCK))
            .thenIdle(3)
            .thenExecute(() -> helper.assertTrue(!isPowered(helper, link), "link stays on"))
            .thenExecute(() -> helper.setBlock(input, Blocks.AIR))
            .thenIdle(3)
            .thenExecute(() -> helper.assertTrue(isPowered(helper, link), "link stays off"))
            .thenExecute(() -> ChipTests.clear(helper))
            .thenSucceed();
    }

    private static void check(GameTestHelper helper, Block gate, Runnable whileOn) {
        UpdateCounter updates = UpdateCounter.around(helper);
        BlockPos sender = new BlockPos(0, 1 + 3 * LAYERS, 0);
        BlockPos source = sender.east();
        placeLink(helper, sender);
        for (int layer = 0; layer < LAYERS; layer++) {
            for (int x = 0; x < GATES; x++) {
                BlockPos pos = gate(x, layer);
                setFloor(helper, pos, Blocks.AIR);
                placeLink(helper, pos.north());
                placeLink(helper, pos.south());
            }
            for (int x = 0; x < GATES; x++) {
                boolean first = x == 0 && gate != CircuitsBlocks.NOT_GATE.get();
                if (first) {
                    placeLink(helper, gate(x, layer));
                } else {
                    helper.setBlock(gate(x, layer), gate.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
                }
            }
        }
        helper.startSequence()
            .thenIdle(3)
            // Links are placed as transmitters
            .thenExecute(() -> receivers(helper, gate).forEach(pos ->
                helper.setBlock(pos, helper.getBlockState(pos).setValue(RedstoneLinkBlock.RECEIVER, true))))
            .thenIdle(3)
            .thenExecute(() -> {
                receivers(helper, gate).forEach(pos -> setFrequency(helper, pos));
                setFrequency(helper, sender);
            })
            .thenIdle(3)
            .thenExecute(() -> helper.setBlock(source, Blocks.REDSTONE_BLOCK))
            .thenExecuteFor(20, updates::assertFew)
            .thenExecute(whileOn)
            .thenExecute(() -> helper.setBlock(source, Blocks.AIR))
            .thenExecuteFor(20, updates::assertFew)
            .thenExecute(() -> clear(helper))
            .thenSucceed();
    }

    private static void clear(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(4, 1 + 3 * LAYERS, 4))) {
            helper.setBlock(pos, Blocks.AIR);
        }
    }

    private static List<BlockPos> receivers(GameTestHelper helper, Block gate) {
        List<BlockPos> receivers = new ArrayList<>();
        for (int layer = 0; layer < LAYERS; layer++) {
            if (gate != CircuitsBlocks.NOT_GATE.get()) receivers.add(gate(0, layer));
            for (int x = 0; x < GATES; x++) receivers.add(gate(x, layer).north());
        }
        return receivers;
    }

    private static void setFrequency(GameTestHelper helper, BlockPos pos) {
        LinkBehaviour link = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(pos), LinkBehaviour.TYPE);
        helper.assertTrue(link != null, "no link at " + pos);
        link.setFrequency(true, new ItemStack(Items.APPLE));
    }
}
