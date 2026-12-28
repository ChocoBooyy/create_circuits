package dev.chocoboy.create_circuits.gametest.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.compat.create.tools.GoggleLines;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.MultiplayerCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import static dev.chocoboy.create_circuits.gametest.ClientCheck.check;

@EventBusSubscriber(modid = CircuitsTestMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CreateMultiplayerCheck {

    private static final BlockPos THRESHOLD = MultiplayerCheck.ORIGIN.south(5);

    private CreateMultiplayerCheck() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        MultiplayerCheck.HOST_SETUP.add(CreateMultiplayerCheck::place);
        MultiplayerCheck.GUEST_CHECKS.add(CreateMultiplayerCheck::verify);
    }

    private static void place(ServerLevel level) {
        level.setBlockAndUpdate(THRESHOLD, CreateCircuitsBlocks.KINETIC_THRESHOLD.get().defaultBlockState()
            .setValue(KineticThresholdBlock.FACING, Direction.WEST));
        level.setBlockAndUpdate(THRESHOLD.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState());
        ((CreativeMotorBlockEntity) level.getBlockEntity(THRESHOLD.west())).generatedSpeed.setValue(256);
    }

    private static void verify(Minecraft minecraft) {
        check(minecraft.level.getBlockState(THRESHOLD).getValue(KineticThresholdBlock.POWERED), "the guest sees the threshold off");
        var lines = ((GoggleLines) minecraft.level.getBlockEntity(MultiplayerCheck.ORIGIN)).getGoggleLines().stream()
            .map(Component::getString).toList();
        check(lines.contains("7 + 5 = 12"), "the guest's goggles show " + lines);
    }
}
