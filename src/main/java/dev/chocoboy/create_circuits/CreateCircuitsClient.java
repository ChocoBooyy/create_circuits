package dev.chocoboy.create_circuits;

import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class CreateCircuitsClient {

    private CreateCircuitsClient() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(CreateCircuitsClient::onClientSetup);
    }

    @SuppressWarnings("deprecation") // the replacement is a render_type in each model file
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> CircuitsBlocks.getAllBlocks().forEach(block ->
            ItemBlockRenderTypes.setRenderLayer(block.get(), RenderType.cutoutMipped())));
        if (CreateCircuits.isCreateLoaded()) {
            CreateCompat.registerPonder();
        }
    }
}
