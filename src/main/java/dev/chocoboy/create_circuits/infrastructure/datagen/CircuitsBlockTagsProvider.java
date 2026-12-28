package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public class CircuitsBlockTagsProvider extends BlockTagsProvider {

    public CircuitsBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                                     ExistingFileHelper helper) {
        super(output, registries, CreateCircuits.MOD_ID, helper);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        CircuitsBlocks.getAllBlocks().forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block.get()));
        // Optional, these don't exist without Create
        CreateCompat.getBlocks().forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).addOptional(block.getId()));
    }
}
