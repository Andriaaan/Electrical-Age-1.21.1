package mods.eln.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import mods.eln.gl.GlFrame;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * EA's render types (P3; 1.21.1 port): the vanilla entity shaders with 1.12's fixed-function choices. Blending off /
 * alpha / additive (halos: SRC_ALPHA, ONE, no depth write) / multiply (DST_COLOR, ZERO, the burnt overlay), culling on
 * or off; alpha-test cutoff 0.1 as 1.12's glAlphaFunc(GREATER, 0.1) (the entity shaders' own). GL_LIGHTING off has no
 * shader of its own here: {@link GlSubmit} gives unlit vertices an upward normal, which the level lights light fully.
 * A subclass of RenderType only to reach the render-state shards; never instantiated.
 */
public abstract class ElnPipelines extends RenderType {
    private ElnPipelines() {
        super("eln_unused", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, () -> {
        }, () -> {
        });
    }

    /** DST_COLOR * src: darkens what is behind (soot). */
    static final TransparencyStateShard MULTIPLY = new TransparencyStateShard("eln_multiply", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
    }, () -> {
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });

    static int index(boolean cull, boolean lit, int blend) {
        return (cull ? 8 : 0) + (lit ? 4 : 0) + blend;
    }

    private static final Map<Integer, Map<ResourceLocation, RenderType>> TYPES = new HashMap<>();

    /** The RenderType for a batch key (memoised per kind and texture). */
    public static RenderType type(GlFrame.Key key, ResourceLocation texture) {
        int blend = switch (key.blend()) {
            case NONE -> 0;
            case ALPHA -> 1;
            case MULTIPLY -> 3;
            default -> 2;
        };
        boolean cull = key.cull();
        int i = index(cull, true, blend);
        return TYPES.computeIfAbsent(i, k -> new HashMap<>()).computeIfAbsent(texture, t -> {
            CompositeState.CompositeStateBuilder s = CompositeState.builder()
                .setShaderState(blend == 0 ? RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER : RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                .setTextureState(new TextureStateShard(t, false, false))
                .setTransparencyState(switch (blend) {
                    case 0 -> NO_TRANSPARENCY;
                    case 1 -> TRANSLUCENT_TRANSPARENCY;
                    case 2 -> LIGHTNING_TRANSPARENCY;
                    default -> MULTIPLY;
                })
                .setCullState(cull ? CULL : NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY);
            if (blend >= 2) s.setWriteMaskState(COLOR_WRITE);
            return create("eln_node_" + i + "_" + t, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536,
                blend == 0, blend != 0, s.createCompositeState(blend == 0));
        });
    }
}
