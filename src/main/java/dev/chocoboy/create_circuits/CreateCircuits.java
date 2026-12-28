package dev.chocoboy.create_circuits;

import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.content.blocks.base.HeldCircuits;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipTicks;
import dev.chocoboy.create_circuits.content.blocks.wire.WireNetworks;
import dev.chocoboy.create_circuits.infrastructure.datagen.CircuitsDatagen;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import dev.chocoboy.create_circuits.registry.CircuitsCreativeTabs;
import dev.chocoboy.create_circuits.registry.CircuitsRecipes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(CreateCircuits.MOD_ID)
public class CreateCircuits {

    public static final String MOD_ID = "create_circuits";
    public static final String CREATE_ID = "create";

    public CreateCircuits(IEventBus modEventBus) {
        CircuitsBlocks.register(modEventBus);
        CircuitsBETypes.register(modEventBus);
        CircuitsComponents.register(modEventBus);
        CircuitsRecipes.register(modEventBus);
        CircuitsCreativeTabs.register(modEventBus);
        modEventBus.addListener(CircuitsDatagen::gatherData);
        WireNetworks.init();
        HeldCircuits.init();
        ChipTicks.init();
        if (isCreateLoaded()) {
            CreateCompat.init(modEventBus);
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CreateCircuitsClient.init(modEventBus);
        }
    }

    public static boolean isCreateLoaded() {
        return ModList.get().isLoaded(CREATE_ID);
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
