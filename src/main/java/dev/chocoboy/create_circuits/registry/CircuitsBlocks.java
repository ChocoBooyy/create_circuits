package dev.chocoboy.create_circuits.registry;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.adder.AdderBlock;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerBlock;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.max.MaxBlock;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.min.MinBlock;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.multiplier.MultiplierBlock;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.subtractor.SubtractorBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipItem;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPackerItem;
import dev.chocoboy.create_circuits.content.blocks.comparison.comparator.SignalComparatorBlock;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.and.AndGateBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.nand.NandGateBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.nor.NorGateBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.not.NotGateBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.or.OrGateBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.selector.SelectorBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.xnor.XnorGateBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.xor.XorGateBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.cell.MemoryCellBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.counter.CounterBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.latch.SRLatchBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.toggle.TFlipFlopBlock;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.CircuitWireBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.WireCrossingBlock;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBlock;
import dev.chocoboy.create_circuits.content.blocks.timing.pulse.PulseBlock;
import dev.chocoboy.create_circuits.content.blocks.values.constant.ConstantBlock;
import dev.chocoboy.create_circuits.content.blocks.values.randomizer.RandomizerBlock;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class CircuitsBlocks {

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateCircuits.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateCircuits.MOD_ID);
    private static final List<DeferredBlock<?>> ALL_BLOCKS = new ArrayList<>();

    public static final DeferredBlock<AndGateBlock> AND_GATE = register("and_gate", AndGateBlock::new);
    public static final DeferredBlock<OrGateBlock> OR_GATE = register("or_gate", OrGateBlock::new);
    public static final DeferredBlock<NotGateBlock> NOT_GATE = register("not_gate", NotGateBlock::new);
    public static final DeferredBlock<NandGateBlock> NAND_GATE = register("nand_gate", NandGateBlock::new);
    public static final DeferredBlock<NorGateBlock> NOR_GATE = register("nor_gate", NorGateBlock::new);
    public static final DeferredBlock<XorGateBlock> XOR_GATE = register("xor_gate", XorGateBlock::new);
    public static final DeferredBlock<XnorGateBlock> XNOR_GATE = register("xnor_gate", XnorGateBlock::new);
    public static final DeferredBlock<AdderBlock> ADDER = register("adder", AdderBlock::new);
    public static final DeferredBlock<SubtractorBlock> SUBTRACTOR = register("subtractor", SubtractorBlock::new);
    public static final DeferredBlock<MultiplierBlock> MULTIPLIER = register("multiplier", MultiplierBlock::new);
    public static final DeferredBlock<MaxBlock> MAX = register("max", MaxBlock::new);
    public static final DeferredBlock<MinBlock> MIN = register("min", MinBlock::new);
    public static final DeferredBlock<SRLatchBlock> SR_LATCH = register("sr_latch", SRLatchBlock::new);
    public static final DeferredBlock<ClockBlock> CLOCK = register("clock", ClockBlock::new);
    public static final DeferredBlock<CounterBlock> COUNTER = register("counter", CounterBlock::new);
    public static final DeferredBlock<TFlipFlopBlock> T_FLIP_FLOP = register("t_flip_flop", TFlipFlopBlock::new);
    public static final DeferredBlock<SignalComparatorBlock> SIGNAL_COMPARATOR = register("signal_comparator", SignalComparatorBlock::new);
    public static final DeferredBlock<NumberDisplayBlock> NUMBER_DISPLAY = register("number_display", NumberDisplayBlock::new);
    public static final DeferredBlock<CircuitWireBlock> CIRCUIT_WIRE = register("circuit_wire", CircuitWireBlock::new);
    public static final DeferredBlock<WireCrossingBlock> WIRE_CROSSING = register("wire_crossing", WireCrossingBlock::new);
    public static final DeferredBlock<MemoryCellBlock> MEMORY_CELL = register("memory_cell", MemoryCellBlock::new);
    public static final DeferredBlock<SelectorBlock> SELECTOR = register("selector", SelectorBlock::new);
    public static final DeferredBlock<DelayBlock> DELAY = register("delay", DelayBlock::new);
    public static final DeferredBlock<PulseBlock> PULSE = register("pulse", PulseBlock::new);
    public static final DeferredBlock<ConstantBlock> CONSTANT = register("constant", ConstantBlock::new);
    public static final DeferredBlock<DividerBlock> DIVIDER = register("divider", DividerBlock::new);
    public static final DeferredBlock<RandomizerBlock> RANDOMIZER = register("randomizer", RandomizerBlock::new);
    public static final DeferredBlock<ChipBlock> CUSTOM_CHIP = register("custom_chip", ChipBlock::new, ChipItem::new);

    public static final DeferredItem<ChipPackerItem> CHIP_PACKER =
        ITEMS.registerItem("chip_packer", ChipPackerItem::new, properties -> properties.stacksTo(1));

    private CircuitsBlocks() {}

    public static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(1.5f, 6.0f)
            .sound(BlockSoundSets.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops();
    }

    private static <T extends Block> DeferredBlock<T> register(
            String name, Function<BlockBehaviour.Properties, T> factory) {
        return register(name, factory, CircuitBlockItem::new);
    }

    private static <T extends Block> DeferredBlock<T> register(
            String name, Function<BlockBehaviour.Properties, T> factory, BiFunction<Block, Item.Properties, Item> itemFactory) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, factory, CircuitsBlocks::properties);
        ITEMS.registerItem(name, properties -> itemFactory.apply(block.get(), properties.useBlockDescriptionPrefix()));
        ALL_BLOCKS.add(block);
        return block;
    }

    public static List<DeferredBlock<?>> getAllBlocks() {
        return Collections.unmodifiableList(ALL_BLOCKS);
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }
}
