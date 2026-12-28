package dev.chocoboy.create_circuits.registry;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipCopyRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CircuitsRecipes {

    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateCircuits.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ChipCopyRecipe>> CHIP_COPY =
        SERIALIZERS.register("chip_copy", () -> ChipCopyRecipe.SERIALIZER);

    private CircuitsRecipes() {}

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }
}
