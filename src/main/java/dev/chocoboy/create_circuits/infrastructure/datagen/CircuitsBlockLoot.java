package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.Set;

public class CircuitsBlockLoot extends BlockLootSubProvider {

    public CircuitsBlockLoot(LootTableSubProvider.Context context) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), context);
    }

    @Override
    protected void generate() {
        getKnownBlocks().forEach(this::dropSelf);
        add(CircuitsBlocks.CUSTOM_CHIP.get(), chip -> LootTable.lootTable().withPool(applyExplosionCondition(chip,
            LootPool.lootPool().setRolls(ContextIntProviders.exactly(1)).add(LootItem.lootTableItem(chip)
                .apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                    .include(CircuitsComponents.CHIP_DESIGN.get()).include(DataComponents.CUSTOM_NAME))))));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return CircuitsBlocks.getAllBlocks().stream().<Block>map(block -> block.get()).toList();
    }
}
