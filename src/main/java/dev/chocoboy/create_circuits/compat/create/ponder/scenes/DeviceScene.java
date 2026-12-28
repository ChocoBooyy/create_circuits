package dev.chocoboy.create_circuits.compat.create.ponder.scenes;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlock;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.DoubleFaceAttachedBlock;
import com.simibubi.create.content.redstone.nixieTube.DoubleFaceAttachedBlock.DoubleAttachFace;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlock;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

final class DeviceScene {

    static final BlockPos LEFT = new BlockPos(1, 1, 1);
    static final BlockPos DEVICE = new BlockPos(1, 1, 2);
    static final BlockPos RIGHT = new BlockPos(1, 1, 3);
    static final BlockPos BACK = new BlockPos(0, 1, 2);
    static final BlockPos DUST = new BlockPos(2, 1, 2);
    static final BlockPos NUMBER = new BlockPos(3, 1, 2);

    final CreateSceneBuilder scene;
    private final SceneBuildingUtil util;

    DeviceScene(SceneBuilder builder, SceneBuildingUtil util, String id, String title) {
        this.scene = new CreateSceneBuilder(builder);
        this.util = util;
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
    }

    static DeviceScene of(SceneBuilder builder, SceneBuildingUtil util, String id, String title, Block device, BlockPos... levers) {
        DeviceScene scene = new DeviceScene(builder, util, id, title);
        scene.place(DEVICE, device.defaultBlockState().setValue(AbstractDeviceBlock.FACING, Direction.WEST));
        scene.place(DUST, Blocks.REDSTONE_WIRE.defaultBlockState()
            .setValue(RedStoneWireBlock.EAST, RedstoneSide.SIDE).setValue(RedStoneWireBlock.WEST, RedstoneSide.SIDE));
        scene.placeNumber(NUMBER);
        for (BlockPos lever : levers) scene.placeLever(lever);
        scene.show();
        return scene;
    }

    void place(BlockPos pos, BlockState state) {
        scene.world().setBlock(pos, state, false);
    }

    void placeNumber(BlockPos pos) {
        place(pos, AllBlocks.ORANGE_NIXIE_TUBE.getDefaultState()
            .setValue(DoubleFaceAttachedBlock.FACE, DoubleAttachFace.FLOOR).setValue(NixieTubeBlock.FACING, Direction.SOUTH));
    }

    void placeLever(BlockPos pos) {
        place(pos, AllBlocks.ANALOG_LEVER.getDefaultState().setValue(AnalogLeverBlock.FACE, AttachFace.FLOOR)
            .setValue(AnalogLeverBlock.FACING, pos.getZ() > 2 ? Direction.NORTH : Direction.SOUTH));
    }

    void show() {
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(20);
    }

    void lever(BlockPos pos, int strength) {
        scene.effects().indicateRedstone(pos);
        scene.world().modifyBlockEntityNBT(util.select().position(pos), AnalogLeverBlockEntity.class,
            nbt -> nbt.putInt("State", strength));
        scene.world().modifyBlock(DEVICE, state -> {
            if (pos.equals(RIGHT)) return state.trySetValue(AbstractDeviceBlock.INPUT_B, strength > 0);
            boolean control = pos.equals(BACK) && state.hasProperty(AbstractDeviceBlock.INPUT_CONTROL);
            return state.trySetValue(control ? AbstractDeviceBlock.INPUT_CONTROL : AbstractDeviceBlock.INPUT_A, strength > 0);
        }, false);
    }

    void pulse(BlockPos pos, Runnable output) {
        lever(pos, 15);
        output.run();
        scene.idle(10);
        lever(pos, 0);
        scene.idle(10);
    }

    void number(BlockPos pos, int value) {
        scene.world().modifyBlockEntityNBT(util.select().position(pos), NixieTubeBlockEntity.class,
            nbt -> nbt.putInt("RedstoneStrength", value));
    }

    void output(int value) {
        scene.world().modifyBlock(DEVICE, state -> state.setValue(AbstractDeviceBlock.ACTIVE, value > 0), false);
        scene.world().modifyBlock(DUST, state -> state.setValue(BlockStateProperties.POWER, value), false);
        number(NUMBER, value);
    }

    void click(BlockPos pos) {
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 30).rightClick();
        scene.idle(10);
    }

    void say(BlockPos pos, String text) {
        say(pos, text, () -> {}, 0);
    }

    void say(BlockPos pos, String text, Runnable during, int ticks) {
        int duration = Math.max(90, ticks);
        scene.overlay().showText(duration)
            .attachKeyFrame()
            .text(text)
            .placeNearTarget()
            .pointAt(util.vector().topOf(pos));
        during.run();
        scene.idle(duration - ticks + 10);
    }
}
