package dev.chocoboy.create_circuits;

import dev.chocoboy.create_circuits.client.ChipPackerOutline;
import dev.chocoboy.create_circuits.client.OutputLightModel;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.compat.create.client.CreateCompatClient;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipItem;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

public final class CreateCircuitsClient {

    private CreateCircuitsClient() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(CreateCircuitsClient::onClientSetup);
        modEventBus.addListener((ModelEvent.RegisterGeometryLoaders event) ->
            event.register(OutputLightModel.LOADER, new OutputLightModel.Loader()));
        ChipPackerOutline.init();
        if (CreateCircuits.isCreateLoaded()) {
            CreateCompatClient.init(modEventBus);
        }
    }

    @SuppressWarnings("deprecation") // the replacement is a render_type in each model file
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> CircuitsBlocks.getAllBlocks().forEach(block ->
            ItemBlockRenderTypes.setRenderLayer(block.get(), RenderType.cutoutMipped())));
        event.enqueueWork(() -> ItemProperties.register(CircuitsBlocks.CUSTOM_CHIP.asItem(), ChipItem.PACKED,
            (stack, level, holder, seed) -> stack.has(CircuitsComponents.CHIP_DESIGN.get()) ? 1 : 0));
        if (CreateCircuits.isCreateLoaded()) {
            CreateCompat.registerPonder();
        }
    }
}
