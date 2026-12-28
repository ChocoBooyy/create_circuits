package dev.chocoboy.create_circuits.compat.create.display;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CircuitsDisplaySources {

    private static final DeferredRegister<DisplaySource> SOURCES =
        DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, CreateCircuits.MOD_ID);

    public static final DeferredHolder<DisplaySource, CircuitOutputDisplaySource> CIRCUIT_OUTPUT =
        SOURCES.register("circuit_output", CircuitOutputDisplaySource::new);

    private CircuitsDisplaySources() {}

    public static void register(IEventBus modEventBus) {
        SOURCES.register(modEventBus);
        modEventBus.addListener(CircuitsDisplaySources::onCommonSetup);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CircuitsBlocks.getAllBlocks().forEach(block ->
            DisplaySource.BY_BLOCK.add(block.get(), CIRCUIT_OUTPUT.get())));
    }
}
