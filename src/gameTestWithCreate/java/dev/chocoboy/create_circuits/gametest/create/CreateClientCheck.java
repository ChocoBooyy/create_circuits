package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.goggles.GoggleOverlayRenderer;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsScreen;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlock;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicOperation;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.ClientCheck;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import static dev.chocoboy.create_circuits.gametest.ClientCheck.check;

@EventBusSubscriber(modid = CircuitsTestMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CreateClientCheck {

    private static BlockPos adder;
    private static BlockPos threshold;
    private static BlockPos placedThreshold;
    private static BlockPos clutch;

    private CreateClientCheck() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ClientCheck.addStep("machines", CreateClientCheck::placeMachines, minecraft -> {});
        ClientCheck.addStep("goggles_adder", minecraft -> lookAt(minecraft, adder), minecraft -> checkOverlay(minecraft, adder));
        ClientCheck.addStep("goggles_threshold", minecraft -> lookAt(minecraft, threshold), minecraft -> checkOverlay(minecraft, threshold));
        ClientCheck.addStep("goggles_clutch", minecraft -> lookAt(minecraft, clutch), minecraft -> checkOverlay(minecraft, clutch));
        ClientCheck.addStep("setting_box", minecraft -> lookAt(minecraft, placedThreshold, true), minecraft ->
            check(setting(minecraft.level, placedThreshold).testHit(minecraft.hitResult.getLocation()), "not on the setting box"));
        ClientCheck.addStep("setting_threshold", minecraft -> open(minecraft, threshold),
            minecraft -> choose(minecraft, new ValueSettings(1, 40)));
        ClientCheck.addStep("setting_clutch", minecraft -> {
            checkSetting(minecraft, threshold, new ValueSettings(1, 40));
            open(minecraft, clutch);
        }, minecraft -> choose(minecraft, new ValueSettings(0, LogicOperation.OR.ordinal())));
        ClientCheck.addStep("clutch_connected", minecraft -> lookAt(minecraft, clutch), minecraft -> {
            checkSetting(minecraft, clutch, new ValueSettings(0, LogicOperation.OR.ordinal()));
            check(minecraft.level.getBlockState(clutch).getValue(LogicClutchBlock.ENGAGED), "the clutch did not connect");
        });
    }

    private static void onServer(Minecraft minecraft, java.util.function.Consumer<ServerLevel> action) {
        var server = minecraft.getSingleplayerServer();
        server.submit(() -> action.accept(server.overworld())).join();
    }

    private static void placeMachines(Minecraft minecraft) {
        BlockPos player = minecraft.player.blockPosition();
        adder = player.offset(-6, 0, 4);
        threshold = player.offset(0, 0, 4);
        clutch = player.offset(6, 0, 4);
        placedThreshold = player.offset(12, 0, 4);
        onServer(minecraft, level -> {
            level.setBlockAndUpdate(adder, CircuitsBlocks.ADDER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            level.setBlockAndUpdate(adder.west(), Blocks.TARGET.defaultBlockState());
            level.setBlockAndUpdate(adder.west(), Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, 7));
            level.setBlockAndUpdate(adder.east(), Blocks.TARGET.defaultBlockState());
            level.setBlockAndUpdate(adder.east(), Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, 5));

            level.setBlockAndUpdate(threshold.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState());
            level.setBlockAndUpdate(threshold, CreateCircuitsBlocks.KINETIC_THRESHOLD.get().defaultBlockState()
                .setValue(KineticThresholdBlock.FACING, Direction.NORTH));

            level.setBlockAndUpdate(placedThreshold, CreateCircuitsBlocks.KINETIC_THRESHOLD.get().defaultBlockState()
                .setValue(KineticThresholdBlock.FACING, Direction.SOUTH));

            level.setBlockAndUpdate(clutch.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
            level.setBlockAndUpdate(clutch, CreateCircuitsBlocks.LOGIC_CLUTCH.get().defaultBlockState());
            level.setBlockAndUpdate(clutch.east(), AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(clutch.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.players().getFirst().setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.asStack());
        });
        onServer(minecraft, level ->
            ((CreativeMotorBlockEntity) level.getBlockEntity(threshold.north())).generatedSpeed.setValue(128));
    }

    private static void lookAt(Minecraft minecraft, BlockPos pos) {
        lookAt(minecraft, pos, false);
    }

    private static void lookAt(Minecraft minecraft, BlockPos pos, boolean center) {
        minecraft.setScreen(null);
        minecraft.options.hideGui = false;
        Vec3 feet = Vec3.atBottomCenterOf(pos.south(2));
        minecraft.player.setPos(feet);
        double top = minecraft.level.getBlockState(pos).getShape(minecraft.level, pos).max(Direction.Axis.Y);
        minecraft.player.lookAt(EntityAnchorArgument.Anchor.EYES,
            center ? new Vec3(pos.getX() + 0.5, pos.getY() + top, pos.getZ() + 0.5)
                : new Vec3(pos.getX() + 0.1, pos.getY() + top, pos.getZ() + 0.9));
        float yaw = minecraft.player.getYRot();
        float pitch = minecraft.player.getXRot();
        onServer(minecraft, level -> level.players().getFirst().connection.teleport(feet.x, feet.y, feet.z, yaw, pitch));
        GoggleOverlayRenderer.hoverTicks = 0;
    }

    private static void checkOverlay(Minecraft minecraft, BlockPos pos) {
        check(minecraft.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos),
            "not looking at " + minecraft.level.getBlockState(pos));
        check(pos.equals(GoggleOverlayRenderer.lastHovered) && GoggleOverlayRenderer.hoverTicks > 0,
            "goggles show nothing for " + minecraft.level.getBlockState(pos));
    }

    private static ScrollValueBehaviour setting(net.minecraft.world.level.Level level, BlockPos pos) {
        return ((SmartBlockEntity) level.getBlockEntity(pos)).getBehaviour(ScrollValueBehaviour.TYPE);
    }

    private static void open(Minecraft minecraft, BlockPos pos) {
        var setting = setting(minecraft.level, pos);
        minecraft.setScreen(new ValueSettingsScreen(pos, setting.createBoard(minecraft.player, null),
            setting.getValueSettings(), setting::newSettingHovered, setting.netId()));
    }

    private static void choose(Minecraft minecraft, ValueSettings value) {
        check(minecraft.screen instanceof ValueSettingsScreen, "the setting screen is not open: " + minecraft.screen);
        ValueSettingsScreen screen = (ValueSettingsScreen) minecraft.screen;
        Vec2 mouse = screen.getCoordinateOfValue(value.row(), value.value());
        screen.mouseReleased(mouse.x, mouse.y, 1);
    }

    private static void checkSetting(Minecraft minecraft, BlockPos pos, ValueSettings expected) {
        onServer(minecraft, level -> {
            ValueSettings actual = setting(level, pos).getValueSettings();
            check(expected.equals(actual), "the screen set " + actual + " instead of " + expected);
        });
    }
}
