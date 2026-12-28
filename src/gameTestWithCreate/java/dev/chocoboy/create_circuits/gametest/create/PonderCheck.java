package dev.chocoboy.create_circuits.gametest.create;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.ClientCheck;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = CircuitsTestMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PonderCheck {

    private PonderCheck() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ClientCheck.EXTRA_CHECKS.add(PonderCheck::playAll);
        for (var circuit : allBlocks()) {
            ClientCheck.addStep("ponder_" + circuit.getId().getPath(), minecraft -> open(minecraft, circuit), minecraft -> {
                ClientCheck.check(minecraft.screen instanceof PonderUI, "the tutorial of " + circuit.getId() + " is not open");
                minecraft.setScreen(null);
            });
        }
    }

    private static List<DeferredBlock<?>> allBlocks() {
        List<DeferredBlock<?>> blocks = new ArrayList<>(CircuitsBlocks.getAllBlocks());
        blocks.addAll(CreateCompat.getBlocks());
        return blocks;
    }

    private static void open(Minecraft minecraft, DeferredBlock<?> circuit) {
        PonderUI screen = PonderUI.of(circuit.getId());
        minecraft.setScreen(screen);
        PonderScene scene = screen.getActiveScene();
        int end = scene.getTotalTime() * 6 / 10;
        while (scene.getCurrentTime() < end && !scene.isFinished()) scene.tick();
    }

    private static void playAll() {
        for (var circuit : allBlocks()) {
            var scenes = PonderIndex.getSceneAccess().compile(circuit.getId());
            ClientCheck.check(scenes.size() == 1, circuit.getId() + " has " + scenes.size() + " tutorials");
            var scene = scenes.getFirst();
            for (int tick = 0; tick < 5000 && !scene.isFinished(); tick++) {
                scene.tick();
            }
            ClientCheck.check(scene.isFinished(), "tutorial for " + circuit.getId() + " did not finish");
        }
        LogUtils.getLogger().info("CLIENT CHECK: played {} tutorials", allBlocks().size());
    }
}
