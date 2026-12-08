package mods.eln.client.render;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/**
 * Geometry loader eln:fluid_store: the fuel barrel ("shape": "barrel") or the storage tank ("tank"), built by
 * StoreShapes, turned to "facing"; "item": true fits it in a block for its item. Textures by name from the model's
 * textures (shell, lid, ...).
 */
public final class StoreModel implements IDynamicBakedModel {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("eln", "fluid_store");

    public static final IGeometryLoader<Unbaked> LOADER = (JsonObject json, JsonDeserializationContext ctx) -> new Unbaked(
        GsonHelper.getAsString(json, "shape"), Direction.byName(GsonHelper.getAsString(json, "facing", "north")),
        GsonHelper.getAsBoolean(json, "item", false));

    public record Unbaked(String shape, Direction facing, boolean item) implements IUnbakedGeometry<Unbaked> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                               ModelState modelState, ItemOverrides overrides) {
            Function<String, TextureAtlasSprite> tex = name -> spriteGetter.apply(context.getMaterial(name));
            boolean tank = shape.equals("tank");
            StoreMesh mesh = tank ? StoreShapes.tank(tex) : StoreShapes.barrel(tex);
            int turns = switch (facing == null ? Direction.NORTH : facing) {
                case EAST -> 1;
                case SOUTH -> 2;
                case WEST -> 3;
                default -> 0;
            };
            double[] centre = item && tank ? new double[]{1, 1, 0.5} : null;
            return new StoreModel(mesh.bake(turns, centre, 0.42), tex.apply("particle"), context.getTransforms());
        }
    }

    private final List<BakedQuad> quads;
    private final TextureAtlasSprite particle;
    private final ItemTransforms transforms;

    StoreModel(List<BakedQuad> quads, TextureAtlasSprite particle, ItemTransforms transforms) {
        this.quads = quads;
        this.particle = particle;
        this.transforms = transforms;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data,
                                    @Nullable RenderType renderType) {
        return side == null ? quads : List.of();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        return ChunkRenderTypeSet.of(RenderType.solid());
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return particle;
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    @Override
    public ItemTransforms getTransforms() {
        return transforms;
    }
}
