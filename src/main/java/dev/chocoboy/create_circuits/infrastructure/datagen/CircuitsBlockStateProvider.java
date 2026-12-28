package dev.chocoboy.create_circuits.infrastructure.datagen;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.clutch.LogicClutchBlock;
import dev.chocoboy.create_circuits.compat.create.registry.CreateCircuitsBlocks;
import dev.chocoboy.create_circuits.compat.create.threshold.KineticThresholdBlock;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipItem;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipSide;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBlock;
import dev.chocoboy.create_circuits.content.blocks.memory.latch.SRLatchBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.CircuitWireBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.WireCrossingBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;

public class CircuitsBlockStateProvider extends BlockStateProvider {

    private static final String WIRE = "block/circuit_wire/circuit_wire_";
    private static final String OVER = "block/wire_crossing/wire_crossing_over_";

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
            } else if (block == CircuitsBlocks.SUBTRACTOR) {
                subtractor(block);
            } else if (block == CircuitsBlocks.CIRCUIT_WIRE) {
                circuitWire();
            } else if (block == CircuitsBlocks.WIRE_CROSSING) {
                wireCrossing();
            } else if (block == CircuitsBlocks.NUMBER_DISPLAY) {
                numberDisplay(block);
            } else if (block == CircuitsBlocks.CUSTOM_CHIP) {
                customChip(block);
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
                    .texture("input", modLoc("block/" + name + "/" + name + "_input" + suffix))
                    .renderType("cutout_mipped"))
                .rotationY(state.getValue(LogicClutchBlock.HORIZONTAL_AXIS) == Direction.Axis.X ? 90 : 0)
                .build();
        });
        itemModels().withExistingParent(name, modLoc("block/" + name + "_off"));
    }

    private void kineticThreshold() {
        circuit(CreateCircuitsBlocks.KINETIC_THRESHOLD, "off", KineticThresholdBlock.FACING,
            state -> onOff(state.getValue(KineticThresholdBlock.POWERED)));
        // CreateCircuitsClient only sets the render layer of blocks without Create
        String name = CreateCircuitsBlocks.KINETIC_THRESHOLD.getId().getPath();
        for (boolean on : new boolean[] {false, true}) {
            models().getBuilder(name + "_" + onOff(on)).renderType("cutout_mipped");
        }
    }

    private void gate(DeferredBlock<?> block) {
        circuit(block, "00", AbstractSignalBlock.FACING,
            state -> bit(state.getValue(AbstractSignalBlock.INPUT_A)) + bit(state.getValue(AbstractSignalBlock.INPUT_B)));
    }

    private void subtractor(DeferredBlock<?> block) {
        String name = block.getId().getPath();
        models().withExistingParent(name + "_11_off", modLoc("block/circuit")).texture("circuit", modLoc("block/" + name + "/" + name + "_11"));
        models().withExistingParent(name + "_11_on", modLoc("block/circuit_inputs"))
            .texture("circuit", modLoc("block/" + name + "/" + name + "_10"))
            .texture("right", modLoc("block/circuit_input_on"));
        getVariantBuilder(block.get()).forAllStates(state -> {
            String model = name + "_" + bit(state.getValue(AbstractSignalBlock.INPUT_A)) + bit(state.getValue(AbstractSignalBlock.INPUT_B));
            return ConfiguredModel.builder()
                .modelFile(model.endsWith("11") ? models().getExistingFile(modLoc("block/" + model)) : texturedModel(name, model, "block/circuit"))
                .rotationY(yRot(state.getValue(AbstractSignalBlock.FACING)))
                .build();
        });
        itemModels().withExistingParent(name, modLoc("block/" + name + "_00"));
    }

    private void gateOneInput(DeferredBlock<?> block) {
        circuit(block, "0", AbstractSignalBlock.FACING, state -> bit(state.getValue(AbstractSignalBlock.INPUT_A)));
    }

    private void latch(DeferredBlock<?> block) {
        circuit(block, "00", AbstractSignalBlock.FACING, state -> {
            boolean a = state.getValue(SRLatchBlock.INPUT_A);
            boolean b = state.getValue(SRLatchBlock.INPUT_B);
            if (!a && !b) return state.getValue(SRLatchBlock.ACTIVE) ? "active" : "00";
            return bit(a) + bit(b);
        });
    }

    private void device(DeferredBlock<?> block) {
        String name = block.getId().getPath();
        getVariantBuilder(block.get()).forAllStates(state -> ConfiguredModel.builder()
            .modelFile(deviceModel(name, state))
            .rotationY(yRot(state.getValue(AbstractDeviceBlock.FACING)))
            .build());
        itemModels().withExistingParent(name, modLoc("block/" + name + "_off"));
    }

    private ModelFile deviceModel(String name, BlockState state) {
        String look = name + "_" + onOff(state.getValue(AbstractDeviceBlock.ACTIVE));
        boolean twoInput = state.hasProperty(AbstractDeviceBlock.INPUT_B);
        List<String> lit = new ArrayList<>();
        if (state.getOptionalValue(AbstractDeviceBlock.INPUT_A).orElse(false)) lit.add(twoInput ? "left" : "back");
        if (state.getOptionalValue(AbstractDeviceBlock.INPUT_B).orElse(false)) lit.add("right");
        if (state.getOptionalValue(AbstractDeviceBlock.INPUT_CONTROL).orElse(false)) lit.add("back");
        if (lit.isEmpty()) return texturedModel(name, look, "block/circuit");
        BlockModelBuilder model = models().withExistingParent(look + "_" + String.join("_", lit), modLoc("block/circuit_inputs"))
            .texture("circuit", modLoc("block/" + name + "/" + look));
        lit.forEach(mark -> model.texture(mark, modLoc("block/circuit_input_on")));
        return model;
    }

    private void numberDisplay(DeferredBlock<?> block) {
        String name = block.getId().getPath();
        getVariantBuilder(block.get()).forAllStates(state -> ConfiguredModel.builder()
            .modelFile(texturedModel(name, name + "_" + state.getValue(NumberDisplayBlock.POWER), "block/circuit_plate"))
            .rotationY(yRot(state.getValue(NumberDisplayBlock.FACING)))
            .build());
        itemModels().withExistingParent(name, modLoc("block/" + name + "_8"));
    }

    private void circuitWire() {
        String name = CircuitsBlocks.CIRCUIT_WIRE.getId().getPath();
        MultiPartBlockStateBuilder wire = getMultipartBuilder(CircuitsBlocks.CIRCUIT_WIRE.get())
            .part().modelFile(wirePlate(name + "_plate")).addModel().end();
        for (boolean on : new boolean[] {false, true}) {
            Integer[] powers = IntStream.rangeClosed(on ? 1 : 0, on ? 15 : 0).boxed().toArray(Integer[]::new);
            // The center is a little lower so the arms don't flicker, and their inner end is unshaded to hide the step
            BlockModelBuilder arm = track(wireModel(name + "_arm_" + onOff(on)), WIRE + onOff(on), 6, 0, 10, 7, 2, Set.of(Direction.DOWN, Direction.SOUTH));
            arm.element().from(6, 1, 7).to(10, 2, 7).shade(false).ao(false).face(Direction.SOUTH).texture("#track").end().end();
            wire.part().modelFile(track(wireModel(name + "_center_" + onOff(on)), WIRE + "center_" + onOff(on), 6, 6, 10, 10, 1.98f, Set.of(Direction.DOWN))).addModel()
                .condition(CircuitWireBlock.POWER, powers).end();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                wire.part().modelFile(arm).rotationY(((int) side.toYRot() + 180) % 360).addModel()
                    .condition(CircuitWireBlock.connection(side), true).condition(CircuitWireBlock.POWER, powers).end();
            }
        }
        BlockModelBuilder item = wirePlate(name + "_item");
        track(item, WIRE + "off", 6, 0, 10, 16);
        track(item, WIRE + "off", 0, 6, 6, 10);
        track(item, WIRE + "off", 10, 6, 16, 10);
        itemModels().getBuilder(name).parent(item);
    }

    private void wireCrossing() {
        String name = CircuitsBlocks.WIRE_CROSSING.getId().getPath();
        MultiPartBlockStateBuilder crossing = getMultipartBuilder(CircuitsBlocks.WIRE_CROSSING.get())
            .part().modelFile(wirePlate(name + "_plate")).addModel().end();
        for (boolean on : new boolean[] {false, true}) {
            Integer[] powers = IntStream.rangeClosed(on ? 1 : 0, on ? 15 : 0).boxed().toArray(Integer[]::new);
            BlockModelBuilder under = wireModel(name + "_under_" + onOff(on));
            track(under, WIRE + onOff(on), 6, 0, 10, 5);
            track(under, WIRE + onOff(on), 6, 11, 10, 16);
            crossing.part().modelFile(under).addModel()
                .condition(WireCrossingBlock.NORTH_SOUTH, powers).end();
            crossing.part().modelFile(track(wireModel(name + "_over_" + onOff(on)), OVER + onOff(on), 0, 6, 16, 10)).addModel()
                .condition(WireCrossingBlock.EAST_WEST, powers).end();
        }
        BlockModelBuilder item = wirePlate(name + "_item");
        track(item, WIRE + "off", 6, 0, 10, 5);
        track(item, WIRE + "off", 6, 11, 10, 16);
        track(item, OVER + "off", 0, 6, 16, 10);
        itemModels().getBuilder(name).parent(item);
    }

    private void customChip(DeferredBlock<?> block) {
        String name = block.getId().getPath();
        MultiPartBlockStateBuilder chip = getMultipartBuilder(block.get());
        BlockModelBuilder blank = chipPackage(name);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            chip.part().modelFile(blank).rotationY(yRot(facing)).addModel().condition(ChipBlock.FACING, facing).end();
        }
        MultiPartBlockStateBuilder.PartBuilder die = chip.part().modelFile(chipDie(wireModel(name + "_die"))).addModel().useOr();
        ChipSide[] used = Arrays.stream(ChipSide.values()).filter(side -> side != ChipSide.NONE).toArray(ChipSide[]::new);
        ChipBlock.SIDES.forEach(side -> die.condition(side, used));
        die.end();
        for (ChipSide use : used) {
            BlockModelBuilder mark = chipMark(name + "_" + use.getSerializedName(), use);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (int i = 0; i < 4; i++) {
                    // The model has the mark in front, but the sides start at the back
                    chip.part().modelFile(mark).rotationY((yRot(facing) + 180 + 90 * i) % 360).addModel()
                        .condition(ChipBlock.FACING, facing).condition(ChipBlock.SIDES.get(i), use).end();
                }
            }
        }
        itemModels().withExistingParent(name, modLoc("block/" + name)).override()
            .predicate(ChipItem.PACKED, 1).model(chipDie(chipPackage(name + "_packed"))).end();
        itemModels().basicItem(CircuitsBlocks.CHIP_PACKER.get());
    }

    private BlockModelBuilder chipPackage(String name) {
        BlockModelBuilder model = wireModel(name).texture("circuit", modLoc("block/custom_chip/custom_chip"));
        model.element().from(0, 0, 0).to(16, 2, 16).allFaces((side, face) -> chipFace(face, side, side == Direction.DOWN ? "#base" : "#circuit")).end();
        model.element().from(2, 2, 2).to(14, 3, 14).allFacesExcept((side, face) -> chipFace(face, side, "#circuit"), Set.of(Direction.DOWN)).end();
        return model;
    }

    private static void chipFace(ModelBuilder<BlockModelBuilder>.ElementBuilder.FaceBuilder face, Direction side, String texture) {
        face.texture(texture);
        if (side == Direction.DOWN) face.cullface(side);
        else if (side != Direction.UP) face.uvs(2, 2, 14, 3);
    }

    private BlockModelBuilder chipDie(BlockModelBuilder model) {
        model.texture("die", modLoc("block/custom_chip/custom_chip_die"));
        model.element().from(4, 3, 4).to(12, 3.25f, 12).allFacesExcept((side, face) -> {
            face.texture("#die");
            if (side.getAxis().isHorizontal()) face.uvs(4, 4, 12, 4.5f);
        }, Set.of(Direction.DOWN)).end();
        return model;
    }

    private BlockModelBuilder chipMark(String name, ChipSide use) {
        BlockModelBuilder model = wireModel(name).texture("mark", modLoc("block/custom_chip/" + name));
        model.element().from(6, 2, 0).to(10, use.isOutput() ? 4 : 2.5f, 2)
            .allFacesExcept((side, face) -> face.texture("#mark").uvs(6, 0, 10, 2), Set.of(Direction.DOWN)).end();
        return model;
    }

    private BlockModelBuilder wireModel(String name) {
        return models().withExistingParent(name, modLoc("block/circuit_plate"));
    }

    private BlockModelBuilder wirePlate(String name) {
        BlockModelBuilder model = wireModel(name);
        model.element().from(0, 0, 0).to(16, 1, 16)
            .allFaces((side, face) -> face.texture("#base").cullface(side == Direction.DOWN ? side : null)).end();
        return model;
    }

    private BlockModelBuilder track(BlockModelBuilder model, String texture, int fromX, int fromZ, int toX, int toZ) {
        return track(model, texture, fromX, fromZ, toX, toZ, 2, Set.of(Direction.DOWN));
    }

    private BlockModelBuilder track(BlockModelBuilder model, String texture, int fromX, int fromZ, int toX, int toZ,
                                    float top, Set<Direction> hidden) {
        String key = texture.startsWith(OVER) ? "over" : "track";
        model.texture(key, modLoc(texture));
        model.element().from(fromX, 1, fromZ).to(toX, top, toZ)
            .allFacesExcept((side, face) -> face.texture("#" + key), hidden).end();
        return model;
    }

    private void circuit(DeferredBlock<?> block, String itemSuffix, DirectionProperty facing,
                         Function<BlockState, String> suffixOf) {
        String name = block.getId().getPath();
        getVariantBuilder(block.get()).forAllStates(state -> ConfiguredModel.builder()
            .modelFile(texturedModel(name, name + "_" + suffixOf.apply(state), "block/circuit"))
            .rotationY(yRot(state.getValue(facing)))
            .build());
        itemModels().withExistingParent(name, modLoc("block/" + name + "_" + itemSuffix));
    }

    private ModelFile texturedModel(String block, String model, String parent) {
        return models().withExistingParent(model, modLoc(parent)).texture("circuit", modLoc("block/" + block + "/" + model));
    }

    private static String onOff(boolean on) {
        return on ? "on" : "off";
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
