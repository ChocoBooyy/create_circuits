package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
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

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateWireGameTests {

    private static final BlockPos CENTER = CircuitBench.CENTER;

    @GameTest(template = "platform")
    public static void wireWithCreate(GameTestHelper helper) {
        helper.setBlock(CENTER, CircuitsBlocks.CIRCUIT_WIRE.get());
        helper.setBlock(CENTER.east(), CircuitsBlocks.CIRCUIT_WIRE.get());
        helper.setBlock(CENTER.west(), AllBlocks.SHAFT.getDefaultState());
        KineticBlockEntity machine = helper.getBlockEntity(CENTER.west());
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> machine.setSpeed(256))
            .thenIdle(10)
            .thenExecute(() -> {
                helper.assertBlockProperty(CENTER.east(), BlockStateProperties.POWER, 15);
                helper.assertValueEqual(CreateToolGameTests.goggles(helper), List.of("Circuit Wire", "Signal: 15"), "goggle text");
                CreateToolGameTests.wrench(helper, CENTER, Direction.UP, false);
                helper.assertBlockPresent(CircuitsBlocks.CIRCUIT_WIRE.get(), CENTER);
                machine.setSpeed(0);
            })
            .thenIdle(10)
            .thenExecute(() -> helper.assertBlockProperty(CENTER.east(), BlockStateProperties.POWER, 0))
            .thenSucceed();
    }

    @GameTest(template = "platform")
    public static void crossingWithCreate(GameTestHelper helper) {
        helper.setBlock(CENTER, CircuitsBlocks.WIRE_CROSSING.get());
        helper.setBlock(CENTER.west(), AllBlocks.SHAFT.getDefaultState());
        KineticBlockEntity machine = helper.getBlockEntity(CENTER.west());
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> machine.setSpeed(256))
            .thenIdle(10)
            .thenExecute(() -> helper.assertValueEqual(CreateToolGameTests.goggles(helper),
                List.of("Wire Crossing", "North to south: 0", "East to west: 15"), "goggle text"))
            .thenSucceed();
    }
}
