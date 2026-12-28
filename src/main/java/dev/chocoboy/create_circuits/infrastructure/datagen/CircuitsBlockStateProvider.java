package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlock;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.latch.SRLatchBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.CircuitWireBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.WireCrossingBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;

public class CircuitsBlockStateProvider extends BlockStateProvider {

    private static final Map<DeferredBlock<?>, String> DEVICE_TEXTURES = Map.ofEntries(
        Map.entry(CircuitsBlocks.CLOCK, "gold_block"),
        Map.entry(CircuitsBlocks.COUNTER, "lapis_block"),
        Map.entry(CircuitsBlocks.T_FLIP_FLOP, "copper_block"),
        Map.entry(CircuitsBlocks.SIGNAL_COMPARATOR, "quartz_block_top"),
        Map.entry(CircuitsBlocks.MEMORY_CELL, "emerald_block"),
        Map.entry(CircuitsBlocks.SELECTOR, "amethyst_block"),
        Map.entry(CircuitsBlocks.DELAY, "netherite_block"),
        Map.entry(CircuitsBlocks.PULSE, "redstone_block"),
        Map.entry(CircuitsBlocks.CONSTANT, "iron_block"),
        Map.entry(CircuitsBlocks.DIVIDER, "diamond_block"),
        Map.entry(CircuitsBlocks.RANDOMIZER, "purpur_block"));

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
            } else if (block == CircuitsBlocks.CIRCUIT_WIRE) {
                circuitWire();
            } else if (block == CircuitsBlocks.WIRE_CROSSING) {
                wireCrossing();
            } else if (block == CircuitsBlocks.NUMBER_DISPLAY) {
                numberDisplay(block);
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

    private void numberDisplay(DeferredBlock<?> block) {
        String name = block.getId().getPath();
        getVariantBuilder(block.get()).forAllStates(state -> {
            int number = state.getValue(NumberDisplayBlock.POWER);
            BlockModelBuilder model = models().withExistingParent(name + "_" + number, modLoc("block/circuit_off"))
                .texture("indicator", mcLoc("block/black_concrete"))
                .texture("particle", mcLoc("block/black_concrete"))
                .texture("segment", mcLoc("block/redstone_block"));
            if (model.getElementCount() == 0) {
                model.element().from(0, 0, 0).to(16, 2, 16)
                    .allFaces((side, face) -> face.texture(side == Direction.DOWN ? "#bottom" : "#indicator")
                        .cullface(side == Direction.DOWN ? side : null)).end();
                if (number < 10) {
                    digit(model, number, 5.5f);
                } else {
                    digit(model, number / 10, 2);
                    digit(model, number % 10, 9);
                }
            }
            return ConfiguredModel.builder().modelFile(model).rotationY(yRot(state.getValue(NumberDisplayBlock.FACING))).build();
        });
        itemModels().withExistingParent(name, modLoc("block/" + name + "_8"));
    }

    private static final String[] SEGMENTS = {"02356789", "2345689", "0235689", "045689", "01234789", "0268", "013456789"};

    private static void digit(BlockModelBuilder model, int digit, float x) {
        float[][] places = {{1, 3, 4, 4}, {1, 7.5f, 4, 8.5f}, {1, 12, 4, 13}, {0, 3, 1, 8}, {4, 3, 5, 8}, {0, 8, 1, 13}, {4, 8, 5, 13}};
        for (int i = 0; i < places.length; i++) {
            if (SEGMENTS[i].indexOf('0' + digit) < 0) continue;
            float[] place = places[i];
            model.element().from(x + place[0], 2, place[1]).to(x + place[2], 2.25f, place[3])
                .allFacesExcept((side, face) -> face.texture("#segment"), Set.of(Direction.DOWN)).end();
        }
    }

    private void circuitWire() {
        String name = CircuitsBlocks.CIRCUIT_WIRE.getId().getPath();
        MultiPartBlockStateBuilder wire = getMultipartBuilder(CircuitsBlocks.CIRCUIT_WIRE.get())
            .part().modelFile(wirePart(name + "_plate", false, new float[][] {})).addModel().end();
        for (boolean on : new boolean[] {false, true}) {
            Integer[] powers = IntStream.rangeClosed(on ? 1 : 0, on ? 15 : 0).boxed().toArray(Integer[]::new);
            String suffix = on ? "_on" : "_off";
            ModelFile arm = wirePart(name + "_arm" + suffix, on, new float[][] {{6, 0, 10, 6}});
            wire.part().modelFile(wirePart(name + "_center" + suffix, on, new float[][] {{6, 6, 10, 10}})).addModel()
                .condition(CircuitWireBlock.POWER, powers).end();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                wire.part().modelFile(arm).rotationY(((int) side.toYRot() + 180) % 360).addModel()
                    .condition(CircuitWireBlock.connection(side), true).condition(CircuitWireBlock.POWER, powers).end();
            }
        }
        itemModels().getBuilder(name).parent(wireItem(name, new float[][] {{6, 0, 10, 16}, {0, 6, 6, 10}, {10, 6, 16, 10}}));
    }

    private void wireCrossing() {
        String name = CircuitsBlocks.WIRE_CROSSING.getId().getPath();
        MultiPartBlockStateBuilder crossing = getMultipartBuilder(CircuitsBlocks.WIRE_CROSSING.get())
            .part().modelFile(wirePart(name + "_plate", false, new float[][] {})).addModel().end();
        for (boolean on : new boolean[] {false, true}) {
            Integer[] powers = IntStream.rangeClosed(on ? 1 : 0, on ? 15 : 0).boxed().toArray(Integer[]::new);
            String suffix = on ? "_on" : "_off";
            crossing.part().modelFile(wirePart(name + "_under" + suffix, on, new float[][] {{6, 0, 10, 5}, {6, 11, 10, 16}})).addModel()
                .condition(WireCrossingBlock.NORTH_SOUTH, powers).end();
            crossing.part().modelFile(wirePart(name + "_over" + suffix, on, new float[][] {{0, 6, 16, 10}})).addModel()
                .condition(WireCrossingBlock.EAST_WEST, powers).end();
        }
        itemModels().getBuilder(name).parent(wireItem(name, new float[][] {{6, 0, 10, 5}, {6, 11, 10, 16}, {0, 6, 16, 10}}));
    }

    private BlockModelBuilder wirePart(String name, boolean on, float[][] tracks) {
        BlockModelBuilder model = models().withExistingParent(name, modLoc("block/circuit_off"))
            .texture("indicator", mcLoc("block/smooth_stone"))
            .texture("particle", mcLoc("block/smooth_stone"))
            .texture("track", mcLoc(on ? "block/redstone_block" : "block/black_concrete"));
        if (tracks.length == 0) plate(model);
        for (float[] track : tracks) {
            model.element().from(track[0], 1, track[1]).to(track[2], 2, track[3])
                .allFacesExcept((side, face) -> face.texture("#track"), Set.of(Direction.DOWN)).end();
        }
        return model;
    }

    private ModelFile wireItem(String name, float[][] tracks) {
        BlockModelBuilder model = wirePart(name + "_item", false, tracks);
        plate(model);
        return model;
    }

    private static void plate(BlockModelBuilder model) {
        model.element().from(0, 0, 0).to(16, 1, 16)
            .allFaces((side, face) -> face.texture(side == Direction.DOWN ? "#bottom" : "#indicator")
                .cullface(side == Direction.DOWN ? side : null)).end();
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
