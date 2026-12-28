package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.ReloadedChunk;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.IntUnaryOperator;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateGameTests {

    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos LEFT = CircuitBench.CENTER.relative(FACING.getClockWise());

    private static final int MAX_DELAY = 10;

    /** Half of the 256 RPM that reads as 15. */
    @GameTest(template = "platform")
    public static void readsSpeed(GameTestHelper helper) {
        helper.setBlock(LEFT, AllBlocks.CREATIVE_MOTOR.getDefaultState());
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.<CreativeMotorBlockEntity>getBlockEntity(LEFT).generatedSpeed.setValue(128))
            .thenIdle(5)
            .thenExecute(() -> {
                helper.assertValueEqual(Math.abs(helper.<KineticBlockEntity>getBlockEntity(LEFT).getSpeed()), 128f, "motor speed");
                assertReads(helper, 8);
            })
            .thenSucceed();
    }

    @GameTest(template = "platform")
    public static void readsStress(GameTestHelper helper) {
        helper.setBlock(LEFT, AllBlocks.SHAFT.getDefaultState());
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                helper.<KineticBlockEntity>getBlockEntity(LEFT).updateFromNetwork(100, 40, 1);
                assertReads(helper, 6);
            })
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 600)
    public static void everyCircuitFollowsMachineChanges(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (var block : CircuitsBlocks.getAllBlocks()) {
            boolean oneInput = block == CircuitsBlocks.NOT_GATE;
            boolean latch = block == CircuitsBlocks.SR_LATCH;
            BlockPos machine = oneInput ? CircuitBench.CENTER.relative(FACING) : LEFT;
            CircuitBench bench = new CircuitBench(helper, block.get(), FACING);
            IntUnaryOperator expected = in -> latch ? (in > 0 ? 15 : 0) : ((AbstractSignalBlock) block.get()).compute(in, 0);
            sequence
                .thenExecute(() -> {
                    CircuitBench.place(helper, block.get(), FACING);
                    helper.setBlock(machine, AllBlocks.SHAFT.getDefaultState());
                })
                .thenIdle(5)
                .thenExecute(() -> bench.assertOutput(expected.applyAsInt(0), "an idle machine"))
                .thenExecute(() -> helper.<KineticBlockEntity>getBlockEntity(machine).updateFromNetwork(100, 40, 1))
                .thenIdle(MAX_DELAY)
                .thenExecute(() -> bench.assertOutput(expected.applyAsInt(6), "40% stress"))
                .thenExecute(() -> helper.<KineticBlockEntity>getBlockEntity(machine).updateFromNetwork(100, 0, 1))
                .thenIdle(MAX_DELAY)
                .thenExecute(() -> bench.assertOutput(latch ? 15 : expected.applyAsInt(0), "no stress"))
                .thenExecute(() -> helper.<KineticBlockEntity>getBlockEntity(machine).setSpeed(256))
                .thenIdle(3)
                .thenExecute(() -> bench.assertOutput(expected.applyAsInt(15), "full speed"));
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void followsARealNetwork(GameTestHelper helper) {
        BlockPos motor = LEFT;
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState());
        CircuitBench bench = new CircuitBench(helper, CircuitsBlocks.MAX.get(), FACING);
        helper.setBlock(CircuitBench.CENTER, bench.circuit().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.<CreativeMotorBlockEntity>getBlockEntity(motor).generatedSpeed.setValue(256))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> bench.assertOutput(15, "256 RPM"))
            .thenExecute(() -> helper.<CreativeMotorBlockEntity>getBlockEntity(motor).generatedSpeed.setValue(-64))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> bench.assertOutput(4, "64 RPM the other way"))
            .thenSucceed();
    }

    @GameTest(template = "platform", timeoutTicks = 50000)
    public static void catchesUpAfterLoading(GameTestHelper helper) {
        ReloadedChunk chunk = new ReloadedChunk(helper, 40);
        BlockPos circuit = chunk.pos(8, 8);
        BlockPos motor = circuit.relative(FACING.getClockWise());
        BlockPos alone = chunk.pos(3, 3);
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> {
                chunk.set(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState());
                for (BlockPos pos : List.of(circuit, alone)) {
                    chunk.set(pos, CircuitsBlocks.MAX.get().defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
                }
            })
            .thenIdle(5)
            .thenExecute(() -> ((CreativeMotorBlockEntity) chunk.blockEntity(motor)).generatedSpeed.setValue(128))
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                helper.assertValueEqual(chunk.output(circuit), 8, "output before unloading");
                for (BlockPos pos : List.of(circuit, alone)) {
                    CompoundTag old = new CompoundTag();
                    old.putInt("Output", 1);
                    chunk.blockEntity(pos).loadCustomOnly(old, helper.getLevel().registryAccess());
                    chunk.blockEntity(pos).setChanged();
                }
            })
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenIdle(MAX_DELAY)
            .thenExecute(() -> {
                helper.assertValueEqual(chunk.output(circuit), 8, "output after loading next to a machine");
                helper.assertValueEqual(chunk.output(alone), 1, "output after loading away from machines");
                chunk.clear(circuit, motor, alone);
                chunk.unload();
            })
            .thenSucceed();
    }

    private static void assertReads(GameTestHelper helper, int expected) {
        helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.MAX.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        new CircuitBench(helper, CircuitsBlocks.MAX.get(), FACING).assertOutput(expected, "a Create block on the left");
    }
}
