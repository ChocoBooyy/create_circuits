package dev.chocoboy.create_circuits;

import dev.chocoboy.create_circuits.client.ChipPackerOutline;
import dev.chocoboy.create_circuits.client.OutputLightModel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class CreateCircuitsClient {

    private CreateCircuitsClient() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener((RegisterEvent event) -> event.register(NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_TYPE,
            OutputLightModel.TYPE, () -> OutputLightModel.Unbaked.CODEC));
        ChipPackerOutline.init();
    }
}
