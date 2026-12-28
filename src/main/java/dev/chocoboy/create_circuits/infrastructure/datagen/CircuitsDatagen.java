package dev.chocoboy.create_circuits.infrastructure.datagen;

import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

public final class CircuitsDatagen {

    public static void gatherEntries(GatherDataRegistryEntriesEvent event) {
        event.recipe(CircuitsRecipeProvider::new);
        event.lootTable(new LootTableProvider.SubProviderEntry(CircuitsBlockLoot::new, LootContextParamSets.BLOCK));
    }

    public static void gatherData(GatherDataEvent.Client event) {
        event.addProvider(CircuitsBlockTagsProvider::new);
        event.addProvider(CircuitsLangProvider::new);
    }
}
