package dev.chocoboy.create_circuits.registry;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.adder.AdderBE;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerBE;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.max.MaxBE;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.min.MinBE;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.multiplier.MultiplierBE;
import dev.chocoboy.create_circuits.content.blocks.arithmetic.subtractor.SubtractorBE;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBE;
import dev.chocoboy.create_circuits.content.blocks.comparison.comparator.SignalComparatorBE;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBE;
import dev.chocoboy.create_circuits.content.blocks.logic.and.AndGateBE;
import dev.chocoboy.create_circuits.content.blocks.logic.nand.NandGateBE;
import dev.chocoboy.create_circuits.content.blocks.logic.nor.NorGateBE;
import dev.chocoboy.create_circuits.content.blocks.logic.not.NotGateBE;
import dev.chocoboy.create_circuits.content.blocks.logic.or.OrGateBE;
import dev.chocoboy.create_circuits.content.blocks.logic.selector.SelectorBE;
import dev.chocoboy.create_circuits.content.blocks.logic.xnor.XnorGateBE;
import dev.chocoboy.create_circuits.content.blocks.logic.xor.XorGateBE;
import dev.chocoboy.create_circuits.content.blocks.memory.cell.MemoryCellBE;
import dev.chocoboy.create_circuits.content.blocks.memory.counter.CounterBE;
import dev.chocoboy.create_circuits.content.blocks.memory.latch.SRLatchBE;
import dev.chocoboy.create_circuits.content.blocks.memory.toggle.TFlipFlopBE;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.content.blocks.wire.WireBlockEntity;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.content.blocks.timing.pulse.PulseBE;
import dev.chocoboy.create_circuits.content.blocks.values.constant.ConstantBE;
import dev.chocoboy.create_circuits.content.blocks.values.randomizer.RandomizerBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CircuitsBETypes {

    private static final DeferredRegister<BlockEntityType<?>> TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateCircuits.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AndGateBE>> AND_GATE =
        register(AndGateBE::new, CircuitsBlocks.AND_GATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OrGateBE>> OR_GATE =
        register(OrGateBE::new, CircuitsBlocks.OR_GATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NotGateBE>> NOT_GATE =
        register(NotGateBE::new, CircuitsBlocks.NOT_GATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NandGateBE>> NAND_GATE =
        register(NandGateBE::new, CircuitsBlocks.NAND_GATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NorGateBE>> NOR_GATE =
        register(NorGateBE::new, CircuitsBlocks.NOR_GATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<XorGateBE>> XOR_GATE =
        register(XorGateBE::new, CircuitsBlocks.XOR_GATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<XnorGateBE>> XNOR_GATE =
        register(XnorGateBE::new, CircuitsBlocks.XNOR_GATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdderBE>> ADDER =
        register(AdderBE::new, CircuitsBlocks.ADDER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SubtractorBE>> SUBTRACTOR =
        register(SubtractorBE::new, CircuitsBlocks.SUBTRACTOR);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MultiplierBE>> MULTIPLIER =
        register(MultiplierBE::new, CircuitsBlocks.MULTIPLIER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MaxBE>> MAX =
        register(MaxBE::new, CircuitsBlocks.MAX);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MinBE>> MIN =
        register(MinBE::new, CircuitsBlocks.MIN);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SRLatchBE>> SR_LATCH =
        register(SRLatchBE::new, CircuitsBlocks.SR_LATCH);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ClockBE>> CLOCK =
        register(ClockBE::new, CircuitsBlocks.CLOCK);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CounterBE>> COUNTER =
        register(CounterBE::new, CircuitsBlocks.COUNTER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TFlipFlopBE>> T_FLIP_FLOP =
        register(TFlipFlopBE::new, CircuitsBlocks.T_FLIP_FLOP);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SignalComparatorBE>> SIGNAL_COMPARATOR =
        register(SignalComparatorBE::new, CircuitsBlocks.SIGNAL_COMPARATOR);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NumberDisplayBE>> NUMBER_DISPLAY =
        register(NumberDisplayBE::new, CircuitsBlocks.NUMBER_DISPLAY);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WireBlockEntity>> CIRCUIT_WIRE =
        register(WireBlockEntity::new, CircuitsBlocks.CIRCUIT_WIRE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WireBlockEntity>> WIRE_CROSSING =
        register(WireBlockEntity::new, CircuitsBlocks.WIRE_CROSSING);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MemoryCellBE>> MEMORY_CELL =
        register(MemoryCellBE::new, CircuitsBlocks.MEMORY_CELL);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SelectorBE>> SELECTOR =
        register(SelectorBE::new, CircuitsBlocks.SELECTOR);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DelayBE>> DELAY =
        register(DelayBE::new, CircuitsBlocks.DELAY);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PulseBE>> PULSE =
        register(PulseBE::new, CircuitsBlocks.PULSE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConstantBE>> CONSTANT =
        register(ConstantBE::new, CircuitsBlocks.CONSTANT);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DividerBE>> DIVIDER =
        register(DividerBE::new, CircuitsBlocks.DIVIDER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RandomizerBE>> RANDOMIZER =
        register(RandomizerBE::new, CircuitsBlocks.RANDOMIZER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChipBE>> CUSTOM_CHIP =
        register(ChipBE::new, CircuitsBlocks.CUSTOM_CHIP);

    private CircuitsBETypes() {}

    @FunctionalInterface
    private interface Factory<T extends BlockEntity> {
        T create(BlockEntityType<?> type, BlockPos pos, BlockState state);
    }

    private static <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> register(
            Factory<T> factory, DeferredBlock<?> block) {
        DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> type =
            DeferredHolder.create(Registries.BLOCK_ENTITY_TYPE, block.getId());
        TYPES.register(block.getId().getPath(), () -> BlockEntityType.Builder
            .of((pos, state) -> factory.create(type.get(), pos, state), block.get())
            .build(null));
        return type;
    }

    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
    }
}
