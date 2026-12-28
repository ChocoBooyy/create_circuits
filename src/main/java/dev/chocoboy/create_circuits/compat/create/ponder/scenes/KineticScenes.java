package dev.chocoboy.create_circuits.compat.create.ponder.scenes;

import com.simibubi.create.AllBlocks;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlock;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlockEntity;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.BACK;
import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.DEVICE;
import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.LEFT;
import static dev.chocoboy.create_circuits.compat.create.ponder.scenes.DeviceScene.RIGHT;

public final class KineticScenes {

    private KineticScenes() {}

    public static void kineticThreshold(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = new DeviceScene(builder, util, "kinetic_threshold", "Watching machines with the Kinetic Threshold");
        BlockPos shaft = DEVICE;
        BlockPos threshold = DEVICE.east();
        BlockPos lamp = threshold.east();
        placeMotor(scene);
        scene.place(shaft, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        scene.place(threshold, CreateCircuitsBlocks.KINETIC_THRESHOLD.get().defaultBlockState()
            .setValue(KineticThresholdBlock.FACING, Direction.WEST));
        scene.place(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
        scene.show();

        scene.scene.world().setKineticSpeed(util.select().fromTo(BACK, shaft), 32);
        scene.say(threshold, "The Kinetic Threshold watches the machine at its input side");
        scene.click(threshold);
        scene.say(threshold, "Hold right-click on its top to choose speed or stress, and the value to reach. Here it is 128 RPM");
        scene.say(shaft, "At 32 RPM the machine is too slow, so the output stays off");
        scene.scene.world().setKineticSpeed(util.select().fromTo(BACK, shaft), 128);
        scene.scene.effects().rotationSpeedIndicator(BACK);
        scene.scene.world().modifyBlock(threshold, state -> state.setValue(KineticThresholdBlock.POWERED, true), false);
        scene.scene.world().modifyBlock(lamp, state -> state.setValue(RedstoneLampBlock.LIT, true), false);
        scene.say(lamp, "Once the machine reaches the value, the output turns on at full strength");
        scene.say(shaft, "The direction in which the machine turns does not matter");
    }

    public static void logicClutch(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = new DeviceScene(builder, util, "logic_clutch", "Controlling machines with the Logic Clutch");
        BlockPos shaft = DEVICE.east();
        BlockPos cogwheel = shaft.east();
        placeMotor(scene);
        scene.place(DEVICE, CreateCircuitsBlocks.LOGIC_CLUTCH.get().defaultBlockState()
            .setValue(LogicClutchBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        scene.place(shaft, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        scene.place(cogwheel, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        for (BlockPos lever : new BlockPos[] {LEFT, RIGHT}) {
            scene.place(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR)
                .setValue(LeverBlock.FACING, lever == LEFT ? Direction.SOUTH : Direction.NORTH));
        }
        // The motor side turns even while disconnected
        scene.scene.world().modifyBlockEntityNBT(util.select().position(DEVICE), LogicClutchBlockEntity.class,
            nbt -> nbt.put("Source", NbtUtils.writeBlockPos(BACK)));
        scene.scene.world().setKineticSpeed(util.select().fromTo(BACK, DEVICE), 32);
        scene.show();

        scene.say(DEVICE, "The Logic Clutch passes rotation on only while its two redstone inputs fit the chosen operation");
        scene.click(DEVICE);
        scene.say(DEVICE, "Hold right-click on it to choose AND, OR, XOR, NAND, NOR or XNOR. Here it is AND");
        flip(scene, util, LEFT);
        scene.say(LEFT, "With AND, one signal is not enough");
        flip(scene, util, RIGHT);
        connect(scene, util, shaft, cogwheel, true);
        scene.say(cogwheel, "With both signals on, the shafts are connected");
        flip(scene, util, LEFT);
        connect(scene, util, shaft, cogwheel, false);
        scene.say(cogwheel, "As soon as one of them turns off, the rotation stops here");
    }

    private static void placeMotor(DeviceScene scene) {
        scene.place(BACK, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST));
    }

    private static void flip(DeviceScene scene, SceneBuildingUtil util, BlockPos lever) {
        scene.scene.effects().indicateRedstone(lever);
        scene.scene.world().toggleRedstonePower(util.select().position(lever));
        scene.scene.idle(5);
    }

    private static void connect(DeviceScene scene, SceneBuildingUtil util, BlockPos from, BlockPos to, boolean connected) {
        scene.scene.world().modifyBlock(DEVICE, state -> state.setValue(LogicClutchBlock.ENGAGED, connected), false);
        scene.scene.world().setKineticSpeed(util.select().fromTo(from, to), connected ? 32 : 0);
        scene.scene.idle(5);
    }
}
