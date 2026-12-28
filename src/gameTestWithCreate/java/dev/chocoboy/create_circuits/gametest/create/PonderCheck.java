package dev.chocoboy.create_circuits.gametest.create;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import dev.chocoboy.create_circuits.gametest.ClientCheck;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = CircuitsTestMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PonderCheck {

    private PonderCheck() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ClientCheck.EXTRA_CHECKS.add(PonderCheck::playAll);
    }

    private static void playAll() {
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            var scenes = PonderIndex.getSceneAccess().compile(circuit.getId());
            ClientCheck.check(scenes.size() == 1, circuit.getId() + " has " + scenes.size() + " tutorials");
            var scene = scenes.getFirst();
            for (int tick = 0; tick < 5000 && !scene.isFinished(); tick++) {
                scene.tick();
            }
            ClientCheck.check(scene.isFinished(), "tutorial for " + circuit.getId() + " did not finish");
        }
        LogUtils.getLogger().info("CLIENT CHECK: played {} tutorials", CircuitsBlocks.getAllBlocks().size());
    }
}
