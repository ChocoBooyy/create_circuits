package dev.chocoboy.create_circuits.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBE;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/** The Subtractor can be on or off with both inputs on, so the block state is not enough. */
public final class OutputLightModel extends BakedModelWrapper<BakedModel> {

    public static final ResourceLocation LOADER = ResourceLocation.fromNamespaceAndPath(CreateCircuits.MOD_ID, "output_light");

    private static final ModelProperty<Boolean> LIT = new ModelProperty<>();

    private final BakedModel lit;

    private OutputLightModel(BakedModel off, BakedModel lit) {
        super(off);
        this.lit = lit;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        boolean on = level.getBlockEntity(pos) instanceof AbstractSignalBE circuit && circuit.getOutput() > 0;
        return on ? data.derive().with(LIT, true).build() : data;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                    ModelData data, @Nullable RenderType renderType) {
        BakedModel shown = Boolean.TRUE.equals(data.get(LIT)) ? lit : originalModel;
        return shown.getQuads(state, side, random, data, renderType);
    }

    private record Geometry(ResourceLocation off, ResourceLocation lit) implements IUnbakedGeometry<Geometry> {

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites,
                               ModelState modelState, ItemOverrides overrides) {
            return new OutputLightModel(baker.bake(off, modelState, sprites), baker.bake(lit, modelState, sprites));
        }

        @Override
        public void resolveParents(Function<ResourceLocation, UnbakedModel> models, IGeometryBakingContext context) {
            models.apply(off).resolveParents(models);
            models.apply(lit).resolveParents(models);
        }
    }

    public static final class Loader implements IGeometryLoader<Geometry> {

        @Override
        public Geometry read(JsonObject json, JsonDeserializationContext context) {
            return new Geometry(ResourceLocation.parse(GsonHelper.getAsString(json, "off")),
                ResourceLocation.parse(GsonHelper.getAsString(json, "lit")));
        }
    }
}
