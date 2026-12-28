package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateGameTests {

    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos LEFT = CircuitBench.CENTER.relative(FACING.getClockWise());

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

    private static void assertReads(GameTestHelper helper, int expected) {
        helper.setBlock(CircuitBench.CENTER, CircuitsBlocks.MAX.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        new CircuitBench(helper, CircuitsBlocks.MAX.get(), FACING).assertOutput(expected, "a Create block on the left");
    }
}
