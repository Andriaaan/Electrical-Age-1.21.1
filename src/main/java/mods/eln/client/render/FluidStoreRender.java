package mods.eln.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.eln.oil.logistics.FluidStoreEntity;
import mods.eln.oil.logistics.FuelTankEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The liquid in a fuel barrel or fuel tank, in the liquid's still texture and tint. A barrel shows it in the sight
 * gauge on each side (texture fuel_barrel_side: the window at pixels x 7-8, rows 2-12); a tank shows a box of it inside
 * the glass, and stacked tanks read as one level (no faces between blocks that are full or empty in step).
 */
public final class FluidStoreRender<T extends FluidStoreEntity> implements BlockEntityRenderer<T> {
    /** Barrel gauge, in block pixels. */
    static final float GX0 = 7, GX1 = 9, GY0 = 3, GY1 = 14, SIDE = 1;
    /** Tank inside, in block pixels. */
    static final float IN = 1.02f;

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        FluidStack f = be.tank.getFluid();
        if (f.isEmpty() || be.fill() <= 0) return;
        var ext = IClientFluidTypeExtensions.of(f.getFluid());
        var tex = ext.getStillTexture(f);
        if (tex == null) return;
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(tex);
        int argb = ext.getTintColor(f);
        VertexConsumer vc = buffers.getBuffer(RenderType.translucent());
        PoseStack.Pose p = pose.last();
        float h = be.fill();
        if (be instanceof FuelTankEntity) {
            var level = be.getLevel();
            var above = level == null ? null : level.getBlockEntity(be.getBlockPos().above());
            var below = level == null ? null : level.getBlockEntity(be.getBlockPos().below());
            boolean fullUp = h >= 0.999f && above instanceof FuelTankEntity a && !a.tank.isEmpty() && a.tank.getFluid().is(f.getFluid());
            boolean joinedDown = below instanceof FuelTankEntity b && !b.tank.isEmpty() && b.tank.getFluid().is(f.getFluid());
            float x0 = IN / 16, x1 = 1 - IN / 16;
            float y0 = joinedDown ? 0 : IN / 16, y1 = fullUp ? 1 : IN / 16 + h * (1 - 2 * IN / 16);
            for (Direction d : Direction.Plane.HORIZONTAL) face(vc, p, sprite, argb, light, d, x0, y0, x1, y1);
            if (!fullUp) face(vc, p, sprite, argb, light, Direction.UP, x0, y1, x1, y1);
            if (!joinedDown) face(vc, p, sprite, argb, light, Direction.DOWN, x0, y0, x1, y0);
        } else {
            float y1 = (GY0 + h * (GY1 - GY0)) / 16;
            for (Direction d : Direction.Plane.HORIZONTAL) gauge(vc, p, sprite, argb, light, d, GX0 / 16, GY0 / 16, GX1 / 16, y1);
        }
    }

    /** A gauge on side d of the barrel, just outside its face (the barrel is 1 pixel in from the block's side). */
    static void gauge(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, int argb, int light, Direction d,
                      float a0, float y0, float a1, float y1) {
        float o = SIDE / 16 - 0.002f;
        switch (d) {
            case NORTH -> quad(vc, p, s, argb, light, d, a1, y0, o, a0, y0, o, a0, y1, o, a1, y1, o);
            case SOUTH -> quad(vc, p, s, argb, light, d, a0, y0, 1 - o, a1, y0, 1 - o, a1, y1, 1 - o, a0, y1, 1 - o);
            case WEST -> quad(vc, p, s, argb, light, d, o, y0, a0, o, y0, a1, o, y1, a1, o, y1, a0);
            default -> quad(vc, p, s, argb, light, d, 1 - o, y0, a1, 1 - o, y0, a0, 1 - o, y1, a0, 1 - o, y1, a1);
        }
    }

    /** A face of the box x0..x1 (also z), y0..y1 facing d. */
    static void face(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, int argb, int light, Direction d,
                     float x0, float y0, float x1, float y1) {
        float z0 = x0, z1 = x1;
        switch (d) {
            case NORTH -> quad(vc, p, s, argb, light, d, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
            case SOUTH -> quad(vc, p, s, argb, light, d, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
            case WEST -> quad(vc, p, s, argb, light, d, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
            case EAST -> quad(vc, p, s, argb, light, d, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
            case UP -> quad(vc, p, s, argb, light, d, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
            case DOWN -> quad(vc, p, s, argb, light, d, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        }
    }

    /** Four corners counter-clockwise seen from outside; the texture spans the quad's width and height. */
    static void quad(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, int argb, int light, Direction d,
                     float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV1();
        // (the texture's height in step with the quad's: a low level shows the bottom of the texture, not a squeeze)
        float frac = Math.max(0, Math.min(1, d.getAxis() == Direction.Axis.Y ? 1 : Math.abs(cy - ay)));
        float vTop = v1 - (v1 - v0) * frac;
        int nx = d.getStepX(), ny = d.getStepY(), nz = d.getStepZ();
        vc.addVertex(p, ax, ay, az).setColor(argb).setUv(u0, v1).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, bx, by, bz).setColor(argb).setUv(u1, v1).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, cx, cy, cz).setColor(argb).setUv(u1, vTop).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, dx, dy, dz).setColor(argb).setUv(u0, vTop).setLight(light).setNormal(p, nx, ny, nz);
    }
}
