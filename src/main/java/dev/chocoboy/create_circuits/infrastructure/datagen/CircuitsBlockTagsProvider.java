package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;

import java.util.concurrent.CompletableFuture;

public class CircuitsBlockTagsProvider extends BlockTagsProvider {

    public CircuitsBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        CircuitsBlocks.getAllBlocks().forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block.unwrapKey().orElseThrow()));
    }
}
