package mods.eln.node.six;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.eln.client.render.ElnRenderErrors;
import mods.eln.client.render.GlSubmit;
import mods.eln.gl.GL11;
import mods.eln.gl.GlFrame;
import mods.eln.misc.Direction;
import mods.eln.misc.UtilsClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a six-node block's elements (1.12 SixNodeRender TESR). Each element render runs its 1.12 draw() against the
 * GL11 shim inside a GlFrame; the frame's batches go to the frame's buffers.
 */
public class SixNodeRender<E extends SixNodeEntity> implements BlockEntityRenderer<E> {

    /** Only blocks with elements (voxel blocks of plain cables and pipes are drawn by their block model). */
    @Override
    public boolean shouldRender(E be, Vec3 cameraPosition) {
        for (SixNodeElementRender r : be.elementRenderList) if (r != null) return BlockEntityRenderer.super.shouldRender(be, cameraPosition);
        return false;
    }

    @Override
    public void render(E be, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        SixNodeElementRender[] renders = be.elementRenderList;
        GlFrame frame = GlSubmit.open(poseStack);
        try {
            GL11.glTranslatef(.5f, .5f, .5f);
            for (int idx = 0; idx < 6; idx++) {
                SixNodeElementRender render = renders[idx];
                if (render == null) continue;
                UtilsClient.glDefaultColor();
                GL11.glPushMatrix();
                Direction.fromInt(idx).glRotateXnRef();
                GL11.glTranslatef(-0.5f, 0f, 0f);
                if (render.burnt && render.drawBurnt()) {
                    GL11.glPopMatrix();
                    continue;
                }
                render.draw();
                GL11.glPopMatrix();
                if (render.burnt) {
                    // 1.12 BurntRender.overlay: the same draw again, multiplied in soot
                    frame.soot = true;
                    UtilsClient.glDefaultColor();
                    GL11.glPushMatrix();
                    Direction.fromInt(idx).glRotateXnRef();
                    GL11.glTranslatef(-0.5f, 0f, 0f);
                    render.draw();
                    GL11.glPopMatrix();
                    frame.soot = false;
                }
            }
        } catch (RuntimeException e) {
            ElnRenderErrors.report("six-node", e);
        } finally {
            GlFrame.close();
        }
        GlSubmit.submit(frame, poseStack, buffers, light);
    }
}
