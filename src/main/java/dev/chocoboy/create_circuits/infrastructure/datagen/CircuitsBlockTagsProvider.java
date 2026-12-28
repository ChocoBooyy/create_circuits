package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public class CircuitsBlockTagsProvider extends BlockTagsProvider {

    private static final TagKey<Block> SAFE_NBT = BlockTags.create(ResourceLocation.fromNamespaceAndPath("create", "safe_nbt"));

    public CircuitsBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                                     ExistingFileHelper helper) {
        super(output, registries, CreateCircuits.MOD_ID, helper);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        CircuitsBlocks.getAllBlocks().forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block.get()));
        // Create's schematics only copy the settings of blocks with this tag
        CircuitsBlocks.getAllBlocks().stream().filter(block -> block.get() instanceof AbstractDeviceBlock || block.get() instanceof ChipBlock)
            .forEach(block -> tag(SAFE_NBT).add(block.get()));
        // Optional, these don't exist without Create
        CreateCompat.getBlocks().forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).addOptional(block.getId()));
    }
}
