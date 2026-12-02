package mods.eln.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.eln.generic.GenericItemBlockUsingDamageDescriptor;
import mods.eln.generic.IDescriptorItem;
import mods.eln.gl.GL11;
import mods.eln.gl.GlFrame;
import mods.eln.misc.UtilsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * R5: a device item drawn as its 3D model (1.12 renderItem outside the GUI). 1.21.1: the item model is a
 * neoforge:separate_transforms model whose GUI view is the flat icon and whose base has a builtin/entity parent
 * (eln:item/device_six / device_transparent / device_obj, which hold the poses), so this renderer gets every other
 * view: "entity" (ground, item frame, head) or "hand". The device draws centred on the block centre, through the GL11
 * shim like the placed blocks.
 */
public class ElnItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static ElnItemRenderer instance;

    private ElnItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static ElnItemRenderer get() {
        if (instance == null) instance = new ElnItemRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers,
                             int light, int overlay) {
        if (!(stack.getItem() instanceof IDescriptorItem i)) return;
        Object d0 = i.getEaDescriptor();
        boolean entity = context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED || context == ItemDisplayContext.HEAD;
        GlFrame frame = GlSubmit.open(poseStack);
        try {
            UtilsClient.glDefaultColor();
            if (d0 instanceof GenericItemBlockUsingDamageDescriptor d && d.hasItemDraw()) {
                GL11.glTranslatef(.5f, .5f, .5f);
                d.drawItem(entity);
            } else if (d0 instanceof mods.eln.generic.GenericItemUsingDamageDescriptor d && d.hasItemDraw()) {
                if (d.itemDrawParent() != null) GL11.glTranslatef(.5f, .5f, .5f); // model items: centred like devices
                d.drawItem(stack, entity);
            }
        } catch (RuntimeException e) {
            ElnRenderErrors.report("item " + stack.getItem(), e);
        } finally {
            GlFrame.close();
        }
        GlSubmit.submit(frame, poseStack, buffers, light);
    }
}
