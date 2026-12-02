package mods.eln.client.render;

import mods.eln.node.voxel.ChiselItem;
import mods.eln.node.voxel.Mimic;
import mods.eln.node.voxel.VoxelNodeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;

/**
 * With a chisel in hand: the outline is the brush box (size and shape: cube, flat layer or tunnel through the block)
 * the next left-click would take away, from the same geometry as ChiselItem.carve (ChiselBrush.box).
 */
public final class ChiselOutline {
    private ChiselOutline() {
    }

    public static void onHighlight(RenderHighlightEvent.Block e) {
        var player = Minecraft.getInstance().player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof ChiselItem)) return;
        var level = player.level();
        var hit = e.getTarget();
        var stack = player.getMainHandItem();
        BlockPos at = ChiselItem.target(hit.getLocation(), hit.getDirection(), true);
        var st = level.getBlockState(at);
        boolean carvable = Mimic.carvable(st) || level.getBlockEntity(at) instanceof VoxelNodeEntity ve && ve.host() != null;
        if (!carvable) return;
        int[] b = ChiselItem.brushBox(hit.getLocation(), hit.getDirection(), ChiselItem.size(stack), ChiselItem.shape(stack), true);
        Vec3 cam = e.getCamera().getPosition();
        var pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(at.getX() + b[0] / 16.0 - cam.x, at.getY() + b[1] / 16.0 - cam.y, at.getZ() + b[2] / 16.0 - cam.z);
        Outlines.box(pose, e.getMultiBufferSource(), (b[3] - b[0]) / 16.0, (b[4] - b[1]) / 16.0, (b[5] - b[2]) / 16.0, 0xC0FF9020);
        pose.popPose();
        e.setCanceled(true);   // instead of the block's outline
    }
}
