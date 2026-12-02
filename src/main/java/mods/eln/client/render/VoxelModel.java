package mods.eln.client.render;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import mods.eln.node.voxel.VoxelGeometry;
import mods.eln.node.voxel.VoxelNodeEntity;
import mods.eln.node.voxel.VoxelPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The voxel node's block model (notes/cables/PLAN.md step 8): its parts (from the block entity's model data) baked
 * into the chunk mesh by VoxelGeometry, instead of drawn every frame. 1.21.1: a geometry loader
 * (models/block/voxel_node.json: {"loader": "eln:voxel_node"}) baking to a dynamic model.
 */
public final class VoxelModel implements IDynamicBakedModel {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("eln", "voxel_node");

    public static final IGeometryLoader<Unbaked> LOADER = (JsonObject json, JsonDeserializationContext ctx) -> new Unbaked();

    public static final class Unbaked implements IUnbakedGeometry<Unbaked> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                               ModelState modelState, ItemOverrides overrides) {
            // every sprite the geometry uses, resolved now (the mesher runs on worker threads)
            Map<ResourceLocation, TextureAtlasSprite> sprites = new HashMap<>();
            for (ResourceLocation id : VoxelGeometry.PIPE) sprites.put(id, spriteGetter.apply(new Material(TextureAtlas.LOCATION_BLOCKS, id)));
            for (int t = 0; t < mods.eln.node.voxel.CablePart.TIERS.length; t++) {
                ResourceLocation id = VoxelGeometry.cableSprite(t);
                sprites.computeIfAbsent(id, k -> spriteGetter.apply(new Material(TextureAtlas.LOCATION_BLOCKS, k)));
            }
            return new VoxelModel(sprites, sprites.get(VoxelGeometry.PIPE[0]));
        }
    }

    private final Map<ResourceLocation, TextureAtlasSprite> sprites;
    private final TextureAtlasSprite particle;

    VoxelModel(Map<ResourceLocation, TextureAtlasSprite> sprites, TextureAtlasSprite particle) {
        this.sprites = sprites;
        this.particle = particle;
    }

    /** Quads of one block, by face (null: unculled); the mesher asks face by face, so the last block's are kept. */
    private record Baked(ModelData data, Map<Direction, List<BakedQuad>> culled, List<BakedQuad> unculled) {
    }

    private static final ThreadLocal<Baked> LAST = new ThreadLocal<>();

    private static BakedModel modelOf(BlockState s) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(s);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data,
                                    @Nullable RenderType renderType) {
        BlockState host = data.get(VoxelNodeEntity.HOST);
        List<BakedQuad> out = new ArrayList<>();
        // the imitated block (a stair a cable runs over: Mimic), with its own model, in its own layers
        if (host != null && data.get(VoxelNodeEntity.CARVED) == null) {
            BakedModel hm = modelOf(host);
            if (renderType == null || hm.getRenderTypes(host, rand, ModelData.EMPTY).contains(renderType))
                out.addAll(hm.getQuads(host, side, rand, ModelData.EMPTY, renderType));
        }
        boolean solidPass = renderType == null || renderType == RenderType.solid();
        if (!solidPass) return out;
        Baked b = LAST.get();
        if (b == null || b.data != data) {
            b = bake(data, host, rand);
            LAST.set(b);
        }
        if (side == null) out.addAll(b.unculled);
        else out.addAll(b.culled.getOrDefault(side, List.of()));
        return out;
    }

    private Baked bake(ModelData data, @Nullable BlockState host, RandomSource rand) {
        Map<Direction, List<BakedQuad>> culled = new EnumMap<>(Direction.class);
        List<BakedQuad> unculled = new ArrayList<>();
        List<int[]> carved = data.get(VoxelNodeEntity.CARVED);
        if (host != null && carved != null) carved(host, rand, carved, culled, unculled);
        List<VoxelPart> ps = data.get(VoxelNodeEntity.PARTS);
        if (ps != null && !ps.isEmpty()) {
            for (VoxelGeometry.Quad g : VoxelGeometry.of(ps, data.get(VoxelNodeEntity.LUGS))) {
                TextureAtlasSprite sprite = sprites.getOrDefault(g.sprite(), particle);
                float[] xyz = g.xyz();
                float nx, ny, nz;
                {   // the face normal from the corners (the later MutableQuad.recomputeNormals)
                    float ax = xyz[6] - xyz[0], ay = xyz[7] - xyz[1], az = xyz[8] - xyz[2];
                    float bx = xyz[9] - xyz[3], by = xyz[10] - xyz[4], bz = xyz[11] - xyz[5];
                    nx = ay * bz - az * by;
                    ny = az * bx - ax * bz;
                    nz = ax * by - ay * bx;
                    float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    if (l > 0) {
                        nx /= l;
                        ny /= l;
                        nz /= l;
                    }
                }
                QuadBakingVertexConsumer q = new QuadBakingVertexConsumer();
                q.setSprite(sprite);
                q.setDirection(Direction.getNearest(nx, ny, nz));
                q.setShade(true);
                q.setHasAmbientOcclusion(true);
                q.setTintIndex(-1);
                int c = g.argb();
                for (int i = 0; i < 4; i++) {
                    q.addVertex(xyz[3 * i], xyz[3 * i + 1], xyz[3 * i + 2])
                        .setColor((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255)
                        .setUv(sprite.getU(g.uv()[2 * i]), sprite.getV(g.uv()[2 * i + 1]))
                        .setNormal(nx, ny, nz);
                }
                BakedQuad quad = q.bakeQuad();
                if (g.face() >= 0) culled.computeIfAbsent(Direction.from3DDataValue(g.face()), k -> new ArrayList<>()).add(quad);
                else unculled.add(quad);
            }
        }
        return new Baked(data, culled, unculled);
    }

    /** What the chisel left of a block: its remaining voxels as boxes, each face in the block's own face texture. */
    private static void carved(BlockState host, RandomSource rand, List<int[]> boxes, Map<Direction, List<BakedQuad>> culled,
                               List<BakedQuad> unculled) {
        BakedModel hm = modelOf(host);
        BakedQuad[] face = new BakedQuad[6];
        for (Direction d : Direction.values()) {
            var qs = hm.getQuads(host, d, rand, ModelData.EMPTY, null);
            if (qs.isEmpty()) qs = hm.getQuads(host, null, rand, ModelData.EMPTY, null);
            if (!qs.isEmpty()) face[d.get3DDataValue()] = qs.get(0);
        }
        for (int[] b : boxes)
            for (Direction d : Direction.values()) {
                BakedQuad src = face[d.get3DDataValue()];
                if (src == null) continue;
                BakedQuad quad = cubeFace(src, d, b[0] / 16f, b[1] / 16f, b[2] / 16f, b[3] / 16f, b[4] / 16f, b[5] / 16f);
                boolean onFace = switch (d) {
                    case DOWN -> b[1] == 0;
                    case UP -> b[4] == 16;
                    case NORTH -> b[2] == 0;
                    case SOUTH -> b[5] == 16;
                    case WEST -> b[0] == 0;
                    case EAST -> b[3] == 16;
                };
                if (onFace) culled.computeIfAbsent(d, k -> new ArrayList<>()).add(quad);
                else unculled.add(quad);
            }
    }

    /** A face of the box in src's sprite and tint, UVs from the position (as a full block face would map). */
    private static BakedQuad cubeFace(BakedQuad src, Direction d, float x0, float y0, float z0, float x1, float y1, float z1) {
        float[][] v = switch (d) {
            case DOWN -> new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
            case UP -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case NORTH -> new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
            case SOUTH -> new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
            case WEST -> new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
            case EAST -> new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
        };
        TextureAtlasSprite s = src.getSprite();
        QuadBakingVertexConsumer q = new QuadBakingVertexConsumer();
        q.setSprite(s);
        q.setDirection(d);
        q.setTintIndex(src.getTintIndex());
        q.setShade(src.isShade());
        q.setHasAmbientOcclusion(true);
        for (float[] p : v) {
            float u = switch (d) {
                case DOWN, UP -> p[0];
                case NORTH -> 1 - p[0];
                case SOUTH -> p[0];
                case WEST -> p[2];
                case EAST -> 1 - p[2];
            };
            float vv = switch (d) {
                case DOWN -> 1 - p[2];
                case UP -> p[2];
                default -> 1 - p[1];
            };
            q.addVertex(p[0], p[1], p[2]).setColor(255, 255, 255, 255).setUv(s.getU(u), s.getV(vv))
                .setNormal(d.getStepX(), d.getStepY(), d.getStepZ());
        }
        return q.bakeQuad();
    }

    /** An imitated block may have translucent faces (stained glass panes): its layers, and solid for the parts. */
    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        BlockState host = data.get(VoxelNodeEntity.HOST);
        if (host == null) return ChunkRenderTypeSet.of(RenderType.solid());
        return ChunkRenderTypeSet.union(ChunkRenderTypeSet.of(RenderType.solid()), modelOf(host).getRenderTypes(host, rand, ModelData.EMPTY));
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        BlockState host = data.get(VoxelNodeEntity.HOST);
        return host == null ? particle : modelOf(host).getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return false;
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
        return ItemTransforms.NO_TRANSFORMS;
    }
}
