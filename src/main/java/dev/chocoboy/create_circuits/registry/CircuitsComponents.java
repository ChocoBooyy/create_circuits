package dev.chocoboy.create_circuits.registry;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipDesign;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CircuitsComponents {

    private static final DeferredRegister.DataComponents COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateCircuits.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ChipDesign>> CHIP_DESIGN =
        COMPONENTS.registerComponentType("chip_design", builder -> builder
            .persistent(ChipDesign.CODEC).networkSynchronized(ChipDesign.STREAM_CODEC).cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> PACKER_CORNER =
        COMPONENTS.registerComponentType("packer_corner", builder -> builder
            .persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    private CircuitsComponents() {}

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }
}
