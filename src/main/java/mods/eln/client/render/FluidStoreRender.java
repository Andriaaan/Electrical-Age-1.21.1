package mods.eln.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.eln.oil.logistics.FluidStoreEntity;
import mods.eln.oil.logistics.StorageTankEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The liquid in a fuel barrel's or storage tank's sight gauge, in the liquid's still texture and tint, up to its level:
 * on the glass of the gauge the model draws (StoreShapes), turned with the block's facing.
 */
public final class FluidStoreRender<T extends FluidStoreEntity> implements BlockEntityRenderer<T> {
    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        FluidStack f = be.tank.getFluid();
        float h = be.fill();
        if (f.isEmpty() || h <= 0) return;
        var ext = IClientFluidTypeExtensions.of(f.getFluid());
        var tex = ext.getStillTexture(f);
        if (tex == null) return;
        TextureAtlasSprite s = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(tex);
        int argb = ext.getTintColor(f) | 0xFF000000;
        boolean tank = be instanceof StorageTankEntity;
        double[] g = tank ? StoreShapes.glass(StoreShapes.T_GX0, StoreShapes.T_GY0, StoreShapes.T_GX1, StoreShapes.T_GY1)
            : StoreShapes.glass(StoreShapes.B_GX0, StoreShapes.B_GY0, StoreShapes.B_GX1, StoreShapes.B_GY1);
        double z = (tank ? StoreShapes.T_GZ : StoreShapes.B_GZ) - 0.0015;
        double top = g[1] + (g[3] - g[1]) * h;
        Direction facing = be.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        int turns = switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        VertexConsumer vc = buffers.getBuffer(RenderType.translucent());
        PoseStack.Pose p = pose.last();
        // corners in the north frame, facing -z, anticlockwise seen from the front: lower right, upper right, upper left, lower left
        double[][] c = {{g[0], g[1], z}, {g[0], top, z}, {g[2], top, z}, {g[2], g[1], z}};
        float u0 = s.getU0(), u1 = s.getU1(), v1 = s.getV1(), vTop = (float) (v1 - (v1 - s.getV0()) * Math.min(1, top - g[1]));
        float[][] uv = {{u0, v1}, {u0, vTop}, {u1, vTop}, {u1, v1}};
        double nx = 0, nz = -1;
        for (int r = 0; r < turns; r++) {
            double t = nx;
            nx = -nz;
            nz = t;
        }
        for (int i = 0; i < 4; i++) {
            double x = c[i][0], zz = c[i][2];
            for (int r = 0; r < turns; r++) {
                double x2 = 1 - zz;
                zz = x;
                x = x2;
            }
            vc.addVertex(p, (float) x, (float) c[i][1], (float) zz).setColor(argb).setUv(uv[i][0], uv[i][1]).setLight(light)
                .setNormal(p, (float) nx, 0, (float) nz);
        }
    }

    @Override
    public AABB getRenderBoundingBox(T be) {
        return new AABB(be.getBlockPos()).inflate(2);
    }
}
