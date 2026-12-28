package dev.chocoboy.create_circuits.client;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBE;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** The Subtractor can be on or off with both inputs on, so the block state is not enough. */
public record OutputLightModel(BlockStateModel off, BlockStateModel lit) implements DynamicBlockStateModel {

    public static final Identifier TYPE = CreateCircuits.asResource("output_light");

    private BlockStateModel shown(BlockAndTintGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AbstractSignalBE circuit && circuit.getOutput() > 0 ? lit : off;
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        shown(level, pos).collectParts(level, pos, state, random, parts);
    }

    @Override
    @Nullable
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return shown(level, pos).createGeometryKey(level, pos, state, random);
    }

    @Override
    public Material.Baked particleMaterial() {
        return off.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return off.materialFlags() | lit.materialFlags();
    }

    public record Unbaked(BlockStateModel.Unbaked off, BlockStateModel.Unbaked lit) implements CustomUnbakedBlockStateModel {

        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                BlockStateModel.Unbaked.CODEC.fieldOf("off").forGetter(Unbaked::off),
                BlockStateModel.Unbaked.CODEC.fieldOf("lit").forGetter(Unbaked::lit))
            .apply(instance, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new OutputLightModel(off.bake(baker), lit.bake(baker));
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            off.resolveDependencies(resolver);
            lit.resolveDependencies(resolver);
        }

        @Override
        public MapCodec<Unbaked> codec() {
            return CODEC;
        }
    }
}
