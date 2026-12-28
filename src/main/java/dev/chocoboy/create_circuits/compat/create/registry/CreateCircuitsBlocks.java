package dev.chocoboy.create_circuits.compat.create.registry;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlock;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlockEntity;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlockEntity;
import dev.chocoboy.create_circuits.registry.CircuitBlockItem;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public final class CreateCircuitsBlocks {

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateCircuits.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateCircuits.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateCircuits.MOD_ID);
    private static final List<DeferredBlock<?>> ALL_BLOCKS = new ArrayList<>();

    public static final DeferredBlock<KineticThresholdBlock> KINETIC_THRESHOLD =
        register("kinetic_threshold", KineticThresholdBlock::new);

    public static final DeferredBlock<LogicClutchBlock> LOGIC_CLUTCH =
        register("logic_clutch", LogicClutchBlock::new);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KineticThresholdBlockEntity>> KINETIC_THRESHOLD_BE =
        BLOCK_ENTITIES.register("kinetic_threshold", () -> BlockEntityType.Builder
            .of(KineticThresholdBlockEntity::new, KINETIC_THRESHOLD.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LogicClutchBlockEntity>> LOGIC_CLUTCH_BE =
        BLOCK_ENTITIES.register("logic_clutch", () -> BlockEntityType.Builder
            .of(LogicClutchBlockEntity::new, LOGIC_CLUTCH.get()).build(null));

    private CreateCircuitsBlocks() {}

    private static <T extends Block> DeferredBlock<T> register(
            String name, Function<BlockBehaviour.Properties, T> factory) {
        DeferredBlock<T> block = BLOCKS.register(name, () -> factory.apply(CircuitsBlocks.properties()));
        ITEMS.register(name, () -> new CircuitBlockItem(block.get(), new Item.Properties()));
        ALL_BLOCKS.add(block);
        return block;
    }

    public static List<DeferredBlock<?>> getAllBlocks() {
        return Collections.unmodifiableList(ALL_BLOCKS);
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
    }
}
