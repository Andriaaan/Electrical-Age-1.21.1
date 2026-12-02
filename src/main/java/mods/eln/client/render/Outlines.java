package mods.eln.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Line boxes for the kit and chisel previews. */
final class Outlines {
    private Outlines() {
    }

    /** A box from the pose's origin to (w, h, d), in the ARGB colour. */
    static void box(PoseStack pose, MultiBufferSource buffers, double w, double h, double d, int argb) {
        LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), 0, 0, 0, w, h, d,
            ((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, ((argb >>> 24) & 255) / 255f);
    }
}
