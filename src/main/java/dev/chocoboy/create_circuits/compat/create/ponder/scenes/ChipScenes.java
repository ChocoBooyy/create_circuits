package dev.chocoboy.create_circuits.compat.create.ponder.scenes;

import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipSide;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ChipScenes {

    private ChipScenes() {}

    public static void customChip(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = new DeviceScene(builder, util, "custom_chip", "Packing a circuit into a Custom Chip");
        BlockPos firstLever = new BlockPos(0, 1, 1);
        BlockPos secondLever = new BlockPos(1, 1, 3);
        BlockPos gate = new BlockPos(1, 1, 1);
        BlockPos inverter = new BlockPos(2, 1, 1);
        BlockPos number = new BlockPos(3, 1, 1);
        scene.place(gate, circuit(CircuitsBlocks.AND_GATE.get().defaultBlockState()));
        scene.place(inverter, circuit(CircuitsBlocks.NOT_GATE.get().defaultBlockState()));
        scene.placeLever(firstLever);
        scene.placeLever(secondLever);
        scene.placeNumber(number);
        scene.show();

        scene.say(gate, "A Custom Chip holds a whole circuit in one block");
        scene.scene.overlay().showControls(util.vector().topOf(gate), Pointing.DOWN, 40)
            .rightClick().withItem(CircuitsBlocks.CHIP_PACKER.toStack());
        scene.scene.idle(50);
        scene.scene.overlay().showControls(util.vector().topOf(inverter), Pointing.DOWN, 40)
            .rightClick().withItem(CircuitsBlocks.CHIP_PACKER.toStack());
        scene.scene.idle(10);
        scene.say(inverter, "Click two opposite corners with a Chip Packer, with a blank chip in your inventory");
        scene.say(number, "What touches the circuit from outside decides which sides are inputs and which are outputs");

        scene.scene.world().hideSection(util.select().layer(1), Direction.UP);
        scene.scene.idle(20);
        for (BlockPos pos : new BlockPos[] {firstLever, secondLever, gate, inverter, number}) {
            scene.scene.world().destroyBlock(pos);
        }
        scene.place(DeviceScene.DEVICE, CircuitsBlocks.CUSTOM_CHIP.get().defaultBlockState()
            .setValue(ChipBlock.FACING, Direction.WEST)
            .setValue(ChipBlock.property(Direction.WEST, Direction.WEST), ChipSide.INPUT_OFF)
            .setValue(ChipBlock.property(Direction.EAST, Direction.WEST), ChipSide.OUTPUT_ON));
        scene.placeLever(DeviceScene.BACK);
        scene.placeNumber(DeviceScene.DUST);
        scene.number(DeviceScene.DUST, 15);
        scene.show();
        scene.say(DeviceScene.DEVICE, "The chip works like the original, and the original stays where it is");
        scene.say(DeviceScene.DEVICE, "Each side has one connection at most. The marks show which sides are used");
        scene.say(DeviceScene.DEVICE, "Craft a packed chip together with blank ones to copy it");
    }

    private static BlockState circuit(BlockState state) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
    }
}
