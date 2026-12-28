package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlock;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.latch.SRLatchBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

public class CircuitsBlockStateProvider extends BlockStateProvider {

    private static final Map<DeferredBlock<?>, String> DEVICE_TEXTURES = Map.of(
        CircuitsBlocks.CLOCK, "gold_block",
        CircuitsBlocks.COUNTER, "lapis_block",
        CircuitsBlocks.T_FLIP_FLOP, "copper_block",
        CircuitsBlocks.SIGNAL_COMPARATOR, "quartz_block_top");

    public CircuitsBlockStateProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, CreateCircuits.MOD_ID, helper);
    }

    @Override
    protected void registerStatesAndModels() {
        for (DeferredBlock<?> block : CircuitsBlocks.getAllBlocks()) {
            if (block == CircuitsBlocks.SR_LATCH) {
                latch(block);
            } else if (block == CircuitsBlocks.NOT_GATE) {
                gateOneInput(block);
            } else if (block.get() instanceof AbstractDeviceBlock) {
                device(block);
            } else {
                gate(block);
            }
        }
        kineticThreshold();
        logicClutch();
    }

    private void logicClutch() {
        DeferredBlock<?> block = CreateCircuitsBlocks.LOGIC_CLUTCH;
        String name = block.getId().getPath();
        getVariantBuilder(block.get()).forAllStates(state -> {
            String suffix = state.getValue(LogicClutchBlock.ENGAGED) ? "_on" : "_off";
            return ConfiguredModel.builder()
                .modelFile(models()
                    .withExistingParent(name + suffix, modLoc("block/logic_clutch_base"))
                    .texture("input", ResourceLocation.fromNamespaceAndPath(CreateCircuits.CREATE_ID, "block/clutch" + suffix))
                    .renderType("cutout_mipped"))
                .rotationY(state.getValue(LogicClutchBlock.HORIZONTAL_AXIS) == Direction.Axis.X ? 90 : 0)
                .build();
        });
        itemModels().withExistingParent(name, modLoc("block/" + name + "_off"));
    }

    private void kineticThreshold() {
        DeferredBlock<?> block = CreateCircuitsBlocks.KINETIC_THRESHOLD;
        String name = block.getId().getPath();
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(CreateCircuits.CREATE_ID, "block/brass_block");
        getVariantBuilder(block.get()).forAllStates(state -> {
            boolean on = state.getValue(KineticThresholdBlock.POWERED);
            return ConfiguredModel.builder()
                .modelFile(models()
                    .withExistingParent(name + (on ? "_on" : "_off"), modLoc(on ? "block/circuit_on" : "block/circuit_off"))
                    .texture("indicator", texture)
                    .texture("particle", texture)
                    .renderType("cutout_mipped"))
                .rotationY(yRot(state.getValue(KineticThresholdBlock.FACING)))
                .build();
        });
        itemModels().withExistingParent(name, modLoc("block/" + name + "_off"));
    }

    private void gate(DeferredBlock<?> block) {
        circuit(block, "00",
            state -> bit(state.getValue(AbstractSignalBlock.INPUT_A)) + bit(state.getValue(AbstractSignalBlock.INPUT_B)),
            state -> ((AbstractSignalBlock) state.getBlock()).isOutputHigh(
                state.getValue(AbstractSignalBlock.INPUT_A), state.getValue(AbstractSignalBlock.INPUT_B)));
    }

    private void gateOneInput(DeferredBlock<?> block) {
        circuit(block, "0",
            state -> bit(state.getValue(AbstractSignalBlock.INPUT_A)),
            state -> ((AbstractSignalBlock) state.getBlock()).isOutputHigh(
                state.getValue(AbstractSignalBlock.INPUT_A), false));
    }

    private void latch(DeferredBlock<?> block) {
        circuit(block, "00",
            state -> {
                boolean a = state.getValue(SRLatchBlock.INPUT_A);
                boolean b = state.getValue(SRLatchBlock.INPUT_B);
                if (!a && !b) return state.getValue(SRLatchBlock.ACTIVE) ? "active" : "00";
                return bit(a) + bit(b);
            },
            state -> state.getValue(SRLatchBlock.ACTIVE));
    }

    private void device(DeferredBlock<?> block) {
        ResourceLocation texture = mcLoc("block/" + DEVICE_TEXTURES.get(block));
        String name = block.getId().getPath();
        getVariantBuilder(block.get()).forAllStates(state -> {
            boolean on = state.getValue(AbstractDeviceBlock.ACTIVE);
            return ConfiguredModel.builder()
                .modelFile(models()
                    .withExistingParent(name + (on ? "_on" : "_off"), modLoc(on ? "block/circuit_on" : "block/circuit_off"))
                    .texture("indicator", texture)
                    .texture("particle", texture))
                .rotationY(yRot(state.getValue(AbstractDeviceBlock.FACING)))
                .build();
        });
        itemModels().withExistingParent(name, modLoc("block/" + name + "_off"));
    }

    private void circuit(DeferredBlock<?> holder, String itemSuffix,
                         Function<BlockState, String> suffixOf, Predicate<BlockState> isOn) {
        Block block = holder.get();
        String name = holder.getId().getPath();
        getVariantBuilder(block).forAllStates(state -> {
            String model = name + "_" + suffixOf.apply(state);
            String texture = "create_circuits:block/" + name + "/" + model;
            return ConfiguredModel.builder()
                .modelFile(models()
                    .withExistingParent(model, modLoc(isOn.test(state) ? "block/circuit_on" : "block/circuit_off"))
                    .texture("indicator", texture)
                    .texture("particle", texture))
                .rotationY(yRot(state.getValue(AbstractSignalBlock.FACING)))
                .build();
        });
        itemModels().withExistingParent(name, modLoc("block/" + name + "_" + itemSuffix));
    }

    private static String bit(boolean value) {
        return value ? "1" : "0";
    }

    private static int yRot(Direction facing) {
        return switch (facing) {
            case WEST  -> 90;
            case NORTH -> 180;
            case EAST  -> 270;
            default    -> 0;
        };
    }
}
