package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlockEntity;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.ReloadedChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class KineticThresholdGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;
    private static final int SPEED = 0;
    private static final int STRESS = 1;

    private static BlockState facing(Direction facing) {
        return CreateCircuitsBlocks.KINETIC_THRESHOLD.get().defaultBlockState().setValue(KineticThresholdBlock.FACING, facing);
    }

    private static ScrollValueBehaviour setting(BlockEntity be) {
        return ((KineticThresholdBlockEntity) be).getBehaviour(ScrollValueBehaviour.TYPE);
    }

    private static void set(GameTestHelper helper, BlockEntity be, int row, int value) {
        setting(be).setValueSettings(FakePlayerFactory.getMinecraft(helper.getLevel()), new ValueSettings(row, value), false);
    }

    private static void assertOutput(GameTestHelper helper, Direction facing, int expected, String when) {
        for (Direction side : Direction.values()) {
            int signal = helper.getLevel().getSignal(helper.absolutePos(CENTER), side.getOpposite());
            helper.assertValueEqual(signal, side == facing.getOpposite() ? expected : 0, when + ": signal to " + side);
        }
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void thresholdFollowsSpeed(GameTestHelper helper) {
        Direction facing = Direction.NORTH;
        BlockPos machine = CENTER.relative(facing);
        BlockPos solid = CENTER.relative(facing.getOpposite());
        helper.setBlock(machine, AllBlocks.SHAFT.getDefaultState());
        helper.setBlock(solid, Blocks.STONE);
        helper.setBlock(solid.above(), Blocks.REDSTONE_LAMP);
        helper.setBlock(CENTER, facing(facing));
        var sequence = helper.startSequence().thenIdle(5)
            .thenExecute(() -> set(helper, helper.getBlockEntity(CENTER), SPEED, 100));
        for (int speed : new int[] {99, 100, -256, 0, 101}) {
            int expected = Math.abs(speed) >= 100 ? 15 : 0;
            sequence
                .thenExecute(() -> helper.<KineticBlockEntity>getBlockEntity(machine).setSpeed(speed))
                .thenIdle(3)
                .thenExecute(() -> {
                    assertOutput(helper, facing, expected, speed + " RPM");
                    helper.assertValueEqual(helper.getLevel().hasNeighborSignal(helper.absolutePos(solid.above())),
                        expected > 0, "signal through the solid block");
                    helper.assertValueEqual(CreateBlockChecks.goggles(helper, CENTER), List.of("Kinetic Threshold",
                        "Speed: " + Math.abs(speed) + " RPM", "Threshold: 100 RPM", "Output: " + expected,
                        Math.abs(speed) + (expected > 0 ? " is at least 100: On" : " is below 100: Off")), "goggle text");
                });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void thresholdFollowsStress(GameTestHelper helper) {
        Direction facing = Direction.EAST;
        BlockPos machine = CENTER.relative(facing);
        helper.setBlock(machine, AllBlocks.SHAFT.getDefaultState());
        helper.setBlock(CENTER, facing(facing));
        var sequence = helper.startSequence().thenIdle(5)
            .thenExecute(() -> set(helper, helper.getBlockEntity(CENTER), STRESS, 40));
        for (int stress : new int[] {79, 80, 200, 0}) {
            sequence
                .thenExecute(() -> helper.<KineticBlockEntity>getBlockEntity(machine).updateFromNetwork(200, stress, 1))
                .thenIdle(3)
                .thenExecute(() -> assertOutput(helper, facing, stress >= 80 ? 15 : 0, stress + " of 200 SU"));
        }
        sequence
            .thenExecute(() -> helper.assertValueEqual(CreateBlockChecks.goggles(helper, CENTER), List.of(
                "Kinetic Threshold", "Stress: 0%", "Threshold: 40%", "Output: 0", "0 is below 40: Off"), "goggle text"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 100)
    public static void thresholdSettings(GameTestHelper helper) {
        Direction facing = Direction.SOUTH;
        BlockPos machine = CENTER.relative(facing);
        helper.setBlock(machine, AllBlocks.SHAFT.getDefaultState());
        helper.setBlock(CENTER, facing(facing));
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                BlockEntity be = helper.getBlockEntity(CENTER);
                helper.assertValueEqual(setting(be).getValueSettings(), new ValueSettings(SPEED, 64), "default setting");
                set(helper, be, STRESS, 256);
                helper.assertValueEqual(setting(be).getValueSettings(), new ValueSettings(STRESS, 100), "highest stress");
                set(helper, be, SPEED, 0);
                helper.assertValueEqual(setting(be).getValueSettings(), new ValueSettings(SPEED, 1), "lowest speed");
                assertOutput(helper, facing, 0, "a stopped machine");
                helper.<KineticBlockEntity>getBlockEntity(machine).setSpeed(32);
                set(helper, be, SPEED, 32);
                assertOutput(helper, facing, 15, "the setting lowered to the speed");
                set(helper, be, SPEED, 33);
                assertOutput(helper, facing, 0, "the setting raised above the speed");
                var board = setting(be).createBoard(null, null);
                helper.assertValueEqual(board.maxValue(), 256, "highest value on the screen");
                helper.assertValueEqual(board.rows().stream().map(row -> row.getString()).toList(),
                    List.of("Speed", "Stress"), "rows on the screen");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 100)
    public static void wrenchTurnsTheThreshold(GameTestHelper helper) {
        BlockPos machine = CENTER.relative(Direction.EAST);
        helper.setBlock(machine, AllBlocks.CREATIVE_MOTOR.getDefaultState());
        helper.setBlock(CENTER, facing(Direction.NORTH));
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.<CreativeMotorBlockEntity>getBlockEntity(machine).generatedSpeed.setValue(128))
            .thenIdle(5)
            .thenExecute(() -> {
                assertOutput(helper, Direction.NORTH, 0, "no machine in front");
                CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
                assertOutput(helper, Direction.EAST, 15, "turned to the machine");
                CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
                assertOutput(helper, Direction.SOUTH, 0, "turned away again");
                CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
                CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
                CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
                assertOutput(helper, Direction.EAST, 15, "turned all the way around");
                helper.destroyBlock(machine);
                assertOutput(helper, Direction.EAST, 0, "the machine removed");
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void thresholdSurvivesReloading(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 100);
        BlockPos threshold = chunk.pos(8, 8);
        BlockPos motor = threshold.north();
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                chunk.set(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState());
                chunk.set(threshold, facing(Direction.NORTH));
            })
            .thenIdle(5)
            .thenExecute(() -> {
                ((CreativeMotorBlockEntity) chunk.blockEntity(motor)).generatedSpeed.setValue(128);
                set(helper, chunk.blockEntity(threshold), SPEED, 100);
            })
            .thenIdle(5)
            .thenExecute(() -> {
                helper.assertTrue(chunk.state(threshold).getValue(KineticThresholdBlock.POWERED), "off before unloading");
                chunk.set(threshold, facing(Direction.NORTH));
                helper.assertFalse(chunk.state(threshold).getValue(KineticThresholdBlock.POWERED), "on while saving");
            })
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenIdle(10)
            .thenExecute(() -> {
                helper.assertValueEqual(setting(chunk.blockEntity(threshold)).getValueSettings(),
                    new ValueSettings(SPEED, 100), "setting after loading");
                helper.assertTrue(chunk.state(threshold).getValue(KineticThresholdBlock.POWERED), "off after loading");
                set(helper, chunk.blockEntity(threshold), STRESS, 55);
            })
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenIdle(10)
            .thenExecute(() -> {
                helper.assertValueEqual(setting(chunk.blockEntity(threshold)).getValueSettings(),
                    new ValueSettings(STRESS, 55), "stress setting after loading");
                chunk.clear(threshold, motor);
                chunk.unload();
            })
            .thenSucceed();
    }
}
