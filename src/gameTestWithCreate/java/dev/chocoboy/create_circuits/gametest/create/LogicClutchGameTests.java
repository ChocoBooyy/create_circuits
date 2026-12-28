package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlock;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlockEntity;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicOperation;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.ReloadedChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class LogicClutchGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;
    private static final int SETTLED = LogicClutchBlockEntity.MIN_TICKS_BETWEEN_SWITCHES + 5;

    private static BlockState clutch(Direction.Axis axis) {
        return CreateCircuitsBlocks.LOGIC_CLUTCH.get().defaultBlockState().setValue(LogicClutchBlock.HORIZONTAL_AXIS, axis);
    }

    private static BlockState motor(Direction facing) {
        return AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, facing);
    }

    private static BlockState shaft(Direction.Axis axis) {
        return AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, axis);
    }

    private static ScrollValueBehaviour setting(BlockEntity be) {
        return ((LogicClutchBlockEntity) be).getBehaviour(ScrollValueBehaviour.TYPE);
    }

    private static void set(GameTestHelper helper, BlockEntity be, LogicOperation operation) {
        setting(be).setValueSettings(FakePlayerFactory.getMinecraft(helper.getLevel()),
            new ValueSettings(0, operation.ordinal()), false);
    }

    private static void power(GameTestHelper helper, Direction side, boolean on) {
        helper.setBlock(CENTER.relative(side), on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
    }

    private static void setSupported(GameTestHelper helper, BlockPos pos, BlockState state) {
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, state);
    }

    private static boolean turns(GameTestHelper helper, BlockPos pos) {
        return helper.<KineticBlockEntity>getBlockEntity(pos).getSpeed() != 0;
    }

    private static void truthTable(GameTestHelper helper, Direction.Axis axis) {
        Direction output = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        Direction sideA = output.getCounterClockWise();
        Direction sideB = output.getClockWise();
        BlockPos driven = CENTER.relative(output);
        helper.setBlock(CENTER.relative(output.getOpposite()), motor(output));
        helper.setBlock(CENTER, clutch(axis));
        helper.setBlock(driven, shaft(axis));
        var sequence = helper.startSequence().thenIdle(5)
            .thenExecute(() -> helper.assertTrue(turns(helper, CENTER.relative(output.getOpposite())), "the motor stands still"));
        for (LogicOperation operation : LogicOperation.values()) {
            for (int inputs = 0; inputs < 4; inputs++) {
                boolean a = (inputs & 1) != 0;
                boolean b = (inputs & 2) != 0;
                boolean expected = switch (operation) {
                    case AND -> a & b;
                    case OR -> a | b;
                    case XOR -> a ^ b;
                    case NAND -> !(a & b);
                    case NOR -> !(a | b);
                    case XNOR -> a == b;
                };
                sequence
                    .thenExecute(() -> {
                        set(helper, helper.getBlockEntity(CENTER), operation);
                        power(helper, sideA, a);
                        power(helper, sideB, b);
                    })
                    .thenIdle(SETTLED)
                    .thenExecute(() -> {
                        String when = axis + " " + operation + " with " + a + " and " + b;
                        helper.assertBlockProperty(CENTER, LogicClutchBlock.ENGAGED, expected);
                        helper.assertValueEqual(turns(helper, driven), expected, when + ": shaft turns");
                    });
            }
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 1000)
    public static void clutchOperationsAlongX(GameTestHelper helper) {
        truthTable(helper, Direction.Axis.X);
    }

    @GameTest(template = "platform", timeoutTicks = 1000)
    public static void clutchOperationsAlongZ(GameTestHelper helper) {
        truthTable(helper, Direction.Axis.Z);
    }

    @GameTest(template = "platform", timeoutTicks = 300)
    public static void clutchDoesNotFlipRapidly(GameTestHelper helper) {
        BlockPos driven = CENTER.east();
        helper.setBlock(CENTER.west(), motor(Direction.EAST));
        helper.setBlock(CENTER, clutch(Direction.Axis.X));
        helper.setBlock(driven, shaft(Direction.Axis.X));
        helper.setBlock(driven.south(), CreateCircuitsBlocks.KINETIC_THRESHOLD.get().defaultBlockState()
            .setValue(KineticThresholdBlock.FACING, Direction.NORTH));
        setSupported(helper, driven.south(2), Blocks.REDSTONE_WIRE.defaultBlockState());
        setSupported(helper, CENTER.south(2), Blocks.REDSTONE_WIRE.defaultBlockState());
        setSupported(helper, CENTER.south(), Blocks.REDSTONE_WIRE.defaultBlockState());

        int measured = 120;
        int[] switches = {0};
        int[] sinceLast = {1000};
        boolean[] engaged = {false};
        var sequence = helper.startSequence().thenIdle(5)
            .thenExecute(() -> {
                helper.<CreativeMotorBlockEntity>getBlockEntity(CENTER.west()).generatedSpeed.setValue(128);
                set(helper, helper.getBlockEntity(CENTER), LogicOperation.NOR);
            });
        for (int tick = 0; tick < measured; tick++) {
            sequence.thenIdle(1).thenExecute(() -> {
                sinceLast[0]++;
                boolean now = helper.getBlockState(CENTER).getValue(LogicClutchBlock.ENGAGED);
                if (now != engaged[0]) {
                    helper.assertTrue(sinceLast[0] >= LogicClutchBlockEntity.MIN_TICKS_BETWEEN_SWITCHES,
                        "switched again after " + sinceLast[0] + " ticks");
                    engaged[0] = now;
                    sinceLast[0] = 0;
                    switches[0]++;
                }
            });
        }
        sequence
            .thenExecute(() -> {
                helper.assertTrue(switches[0] >= 4, "the loop only switched " + switches[0] + " times, so nothing was tested");
                helper.assertBlockPresent(AllBlocks.SHAFT.get(), driven);
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 100)
    public static void clutchKeepsItsInputsApart(GameTestHelper helper) {
        helper.setBlock(CENTER, clutch(Direction.Axis.X));
        setSupported(helper, CENTER.south(), Blocks.REDSTONE_WIRE.defaultBlockState());
        setSupported(helper, CENTER.north(), Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.NORTH));
        helper.setBlock(CENTER.north(2), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
            .thenIdle(SETTLED)
            .thenExecute(() -> {
                helper.assertBlockProperty(CENTER.north(), RepeaterBlock.POWERED, true);
                helper.assertBlockProperty(CENTER.south(), BlockStateProperties.POWER, 0);
                helper.assertValueEqual(CreateBlockChecks.goggles(helper, CENTER), List.of("Logic Clutch",
                    "North input: On", "South input: Off", "Shaft: Disconnected", "On AND Off = Off"), "goggle text");
                set(helper, helper.getBlockEntity(CENTER), LogicOperation.XOR);
            })
            .thenIdle(SETTLED)
            .thenExecute(() -> helper.assertValueEqual(CreateBlockChecks.goggles(helper, CENTER), List.of("Logic Clutch",
                "North input: On", "South input: Off", "Shaft: Connected", "On XOR Off = On"), "goggle text"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void wrenchTurnsTheClutch(GameTestHelper helper) {
        helper.setBlock(CENTER.west(), motor(Direction.EAST));
        helper.setBlock(CENTER.east(), shaft(Direction.Axis.X));
        helper.setBlock(CENTER, clutch(Direction.Axis.X));
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> set(helper, helper.getBlockEntity(CENTER), LogicOperation.NOR))
            .thenIdle(SETTLED)
            .thenExecute(() -> {
                helper.assertTrue(turns(helper, CENTER.east()), "the shaft stands still before turning the clutch");
                CreateToolGameTests.wrench(helper, CENTER, Direction.NORTH, false);
                helper.assertBlockProperty(CENTER, LogicClutchBlock.HORIZONTAL_AXIS, Direction.Axis.Z);
                helper.setBlock(CENTER.north(), Blocks.REDSTONE_BLOCK);
            })
            .thenIdle(SETTLED)
            .thenExecute(() -> {
                helper.assertFalse(turns(helper, CENTER.east()), "the shaft turns although the clutch points away");
                helper.assertBlockProperty(CENTER, LogicClutchBlock.ENGAGED, true);
                CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
                helper.assertBlockProperty(CENTER, LogicClutchBlock.HORIZONTAL_AXIS, Direction.Axis.X);
            })
            .thenIdle(SETTLED)
            .thenExecute(() -> {
                helper.assertBlockProperty(CENTER, LogicClutchBlock.ENGAGED, false);
                helper.assertFalse(turns(helper, CENTER.east()), "the clutch did not read its new input");
                helper.setBlock(CENTER.north(), Blocks.AIR);
            })
            .thenIdle(SETTLED)
            .thenExecute(() -> helper.assertTrue(turns(helper, CENTER.east()), "the shaft stands still after turning back"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void clutchSurvivesReloading(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 160);
        BlockPos clutch = chunk.pos(8, 8);
        BlockPos open = chunk.pos(8, 4);
        List<BlockPos> clutches = List.of(clutch, open);
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                for (BlockPos pos : clutches) {
                    chunk.set(pos.west(), motor(Direction.EAST));
                    chunk.set(pos.east(), shaft(Direction.Axis.X));
                    chunk.set(pos, clutch(Direction.Axis.X));
                }
                chunk.set(clutch.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            })
            .thenIdle(5)
            .thenExecute(() -> {
                set(helper, chunk.blockEntity(clutch), LogicOperation.XOR);
                set(helper, chunk.blockEntity(open), LogicOperation.OR);
            })
            .thenIdle(SETTLED)
            .thenExecute(() -> assertClutches(helper, chunk, clutch, open, "before unloading"))
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenIdle(SETTLED)
            .thenExecute(() -> {
                assertClutches(helper, chunk, clutch, open, "after loading");
                helper.assertValueEqual(setting(chunk.blockEntity(clutch)).getValue(), LogicOperation.XOR.ordinal(), "operation");
                helper.assertValueEqual(setting(chunk.blockEntity(open)).getValue(), LogicOperation.OR.ordinal(), "operation");
                chunk.clear(clutch.north());
            })
            .thenIdle(SETTLED)
            .thenExecute(() -> {
                helper.assertFalse(turns(chunk, clutch.east()), "the loaded clutch does not switch");
                for (BlockPos pos : clutches) {
                    chunk.clear(pos.west(), pos.east(), pos);
                }
                chunk.unload();
            })
            .thenSucceed();
    }

    private static boolean turns(ReloadedChunk chunk, BlockPos pos) {
        return ((KineticBlockEntity) chunk.blockEntity(pos)).getSpeed() != 0;
    }

    private static void assertClutches(GameTestHelper helper, ReloadedChunk chunk, BlockPos closed, BlockPos open, String when) {
        helper.assertTrue(turns(chunk, closed.east()), "the connected clutch does not pass rotation " + when);
        helper.assertTrue(turns(chunk, open.west()), "a motor stands still " + when);
        helper.assertFalse(turns(chunk, open.east()), "the disconnected clutch passes rotation " + when);
    }
}
