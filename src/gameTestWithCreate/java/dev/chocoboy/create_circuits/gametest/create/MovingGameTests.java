package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.BearingBlock;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.utility.BlockHelper;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.base.Adjustable;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class MovingGameTests {

    private static final BlockPos BEARING = new BlockPos(2, 1, 2);
    private static final BlockPos CIRCUIT = BEARING.above();
    private static final BlockPos COPY = new BlockPos(4, 3, 2);

    private static List<DeferredBlock<?>> allBlocks() {
        List<DeferredBlock<?>> blocks = new ArrayList<>(CircuitsBlocks.getAllBlocks());
        blocks.addAll(CreateCompat.getBlocks());
        return blocks;
    }

    private static void place(GameTestHelper helper, DeferredBlock<?> circuit) {
        helper.setBlock(CIRCUIT, Blocks.AIR);
        helper.setBlock(CIRCUIT, circuit.get());
        BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(CIRCUIT));
        if (be instanceof Adjustable adjustable) adjustable.step(1);
        if (be instanceof SmartBlockEntity smart) smart.getBehaviour(ScrollValueBehaviour.TYPE).setValue(3);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(CIRCUIT.relative(side), Blocks.REDSTONE_BLOCK);
            helper.setBlock(CIRCUIT.relative(side), Blocks.AIR);
        }
    }

    private static String setting(GameTestHelper helper, BlockPos pos) {
        BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (be instanceof Adjustable adjustable) return adjustable.describeSetting().getString();
        return be instanceof SmartBlockEntity smart ? "value " + smart.getBehaviour(ScrollValueBehaviour.TYPE).getValue() : "";
    }

    private static CompoundTag save(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)).saveWithoutMetadata(helper.getLevel().registryAccess());
    }

    @GameTest(template = "platform")
    public static void schematicsKeepTheSettings(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var circuit : allBlocks()) {
            place(helper, circuit);
            BlockState state = helper.getBlockState(CIRCUIT);
            BlockEntity be = level.getBlockEntity(helper.absolutePos(CIRCUIT));

            var required = ItemRequirement.of(state, be).getRequiredItems();
            helper.assertTrue(required.size() == 1 && required.getFirst().stack.is(circuit.get().asItem())
                && required.getFirst().stack.getCount() == 1, circuit.getId() + " costs " + required);

            helper.setBlock(COPY, Blocks.AIR);
            BlockHelper.placeSchematicBlock(level, state, helper.absolutePos(COPY), ItemStack.EMPTY,
                BlockHelper.prepareBlockEntityData(level, state, be));
            helper.assertBlockPresent(circuit.get(), COPY);
            helper.assertValueEqual(setting(helper, COPY), setting(helper, CIRCUIT), circuit.getId() + " from a schematic: setting");
        }
        printConstant(helper);
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> {
                helper.assertBlockProperty(COPY, AbstractDeviceBlock.ACTIVE, true);
                helper.assertBlockProperty(COPY.south(), BlockStateProperties.POWER, 4);
            })
            .thenSucceed();
    }

    private static void printConstant(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(COPY, Blocks.AIR);
        helper.setBlock(CIRCUIT, CircuitsBlocks.CONSTANT.get());
        BlockEntity constant = level.getBlockEntity(helper.absolutePos(CIRCUIT));
        for (int i = 0; i < 5; i++) ((Adjustable) constant).step(1);
        helper.setBlock(COPY.south(), CircuitsBlocks.CIRCUIT_WIRE.get());
        BlockState state = helper.getBlockState(CIRCUIT);
        BlockHelper.placeSchematicBlock(level, state, helper.absolutePos(COPY), ItemStack.EMPTY,
            BlockHelper.prepareBlockEntityData(level, state, constant));
    }

    private static MechanicalBearingBlockEntity placeBearing(GameTestHelper helper) {
        helper.setBlock(BEARING, Blocks.AIR);
        helper.setBlock(BEARING, AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BearingBlock.FACING, Direction.UP));
        return helper.getBlockEntity(BEARING);
    }

    private static void move(GameTestHelper helper, MechanicalBearingBlockEntity bearing) {
        bearing.assemble();
        helper.assertBlockPresent(Blocks.AIR, CIRCUIT);
        bearing.disassemble();
    }

    @GameTest(template = "platform", timeoutTicks = 400)
    public static void contraptionsKeepTheData(GameTestHelper helper) {
        var sequence = helper.startSequence();
        BlockState[] state = new BlockState[1];
        CompoundTag[] data = new CompoundTag[1];
        String[] setting = new String[1];
        for (var circuit : allBlocks()) {
            boolean steady = CircuitsBlocks.getAllBlocks().contains(circuit) && circuit != CircuitsBlocks.CLOCK && circuit != CircuitsBlocks.DELAY && circuit != CircuitsBlocks.PULSE;
            sequence.thenExecute(() -> {
                    MechanicalBearingBlockEntity bearing = placeBearing(helper);
                    place(helper, circuit);
                    state[0] = helper.getBlockState(CIRCUIT);
                    data[0] = save(helper, CIRCUIT);
                    setting[0] = setting(helper, CIRCUIT);
                    move(helper, bearing);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertBlockPresent(circuit.get(), CIRCUIT);
                    helper.assertValueEqual(setting(helper, CIRCUIT), setting[0], circuit.getId() + " after moving: setting");
                    if (steady) {
                        helper.assertValueEqual(helper.getBlockState(CIRCUIT), state[0], circuit.getId() + " after moving: state");
                        helper.assertValueEqual(save(helper, CIRCUIT), data[0], circuit.getId() + " after moving: data");
                    }
                });
        }
        sequence.thenSucceed();
    }

    /** Moving loses scheduled ticks. */
    @GameTest(template = "platform", timeoutTicks = 200)
    public static void circuitsGoOnAfterMoving(GameTestHelper helper) {
        int[] changes = {0};
        boolean[] last = {false};
        helper.startSequence()
            .thenExecute(() -> moveWhileOn(helper, CircuitsBlocks.PULSE))
            .thenIdle(6)
            .thenExecute(() -> helper.assertBlockProperty(CIRCUIT, AbstractDeviceBlock.ACTIVE, false))
            .thenExecute(() -> {
                MechanicalBearingBlockEntity bearing = placeBearing(helper);
                helper.setBlock(CIRCUIT, Blocks.AIR);
                helper.setBlock(CIRCUIT, CircuitsBlocks.DELAY.get());
                helper.setBlock(CIRCUIT.north(), Blocks.REDSTONE_BLOCK);
                move(helper, bearing);
            })
            .thenIdle(25)
            .thenExecute(() -> helper.assertBlockProperty(CIRCUIT, AbstractDeviceBlock.ACTIVE, true))
            .thenExecute(() -> helper.setBlock(CIRCUIT.north(), Blocks.AIR))
            .thenExecute(() -> {
                MechanicalBearingBlockEntity bearing = placeBearing(helper);
                helper.setBlock(CIRCUIT, Blocks.AIR);
                helper.setBlock(CIRCUIT, CircuitsBlocks.CLOCK.get());
                move(helper, bearing);
            })
            .thenExecuteFor(60, () -> {
                boolean on = helper.getBlockState(CIRCUIT).getValue(AbstractDeviceBlock.ACTIVE);
                if (on != last[0]) changes[0]++;
                last[0] = on;
            })
            .thenExecute(() -> helper.assertTrue(changes[0] >= 4, "the clock stands still"))
            .thenSucceed();
    }

    private static void moveWhileOn(GameTestHelper helper, DeferredBlock<?> circuit) {
        MechanicalBearingBlockEntity bearing = placeBearing(helper);
        helper.setBlock(CIRCUIT, circuit.get());
        helper.setBlock(CIRCUIT.north(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(CIRCUIT, AbstractDeviceBlock.ACTIVE, true);
        helper.setBlock(CIRCUIT.north(), Blocks.AIR);
        move(helper, bearing);
    }
}
