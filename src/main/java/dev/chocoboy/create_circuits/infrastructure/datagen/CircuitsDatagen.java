package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class CircuitsDatagen {

    public static void gatherData(GatherDataEvent event) {
        if (!CreateCircuits.isCreateLoaded()) {
            throw new IllegalStateException("Data generation needs Create, for its recipes and tutorial texts");
        }
        DataGenerator gen = event.getGenerator();
        PackOutput output = gen.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        gen.addProvider(event.includeServer(), new CircuitsRecipeProvider(output, lookupProvider));
        gen.addProvider(event.includeServer(), new CircuitsBlockTagsProvider(output, lookupProvider, event.getExistingFileHelper()));
        gen.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(),
            List.of(new LootTableProvider.SubProviderEntry(CircuitsBlockLoot::new, LootContextParamSets.BLOCK)), lookupProvider));
        gen.addProvider(event.includeClient(), new CircuitsBlockStateProvider(output, event.getExistingFileHelper()));
        gen.addProvider(event.includeClient(), new CircuitsLangProvider(output));
    }
}
