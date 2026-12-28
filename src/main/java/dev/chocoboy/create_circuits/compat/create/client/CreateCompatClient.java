package dev.chocoboy.create_circuits.compat.create.client;

import com.simibubi.create.content.kinetics.transmission.SplitShaftRenderer;
import com.simibubi.create.content.kinetics.transmission.SplitShaftVisual;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class CreateCompatClient {

    private CreateCompatClient() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(CreateCompatClient::onRegisterRenderers);
        modEventBus.addListener(CreateCompatClient::onClientSetup);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateCircuitsBlocks.LOGIC_CLUTCH_BE.get(), SplitShaftRenderer::new);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(CreateCircuitsBlocks.LOGIC_CLUTCH_BE.get())
            .factory(SplitShaftVisual::new)
            .skipVanillaRender(clutch -> true)
            .apply());
    }
}
