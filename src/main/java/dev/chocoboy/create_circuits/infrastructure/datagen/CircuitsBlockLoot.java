package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

import java.util.Set;

public class CircuitsBlockLoot extends BlockLootSubProvider {

    public CircuitsBlockLoot(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        getKnownBlocks().forEach(this::dropSelf);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return CircuitsBlocks.getAllBlocks().stream().<Block>map(block -> block.get()).toList();
    }
}
