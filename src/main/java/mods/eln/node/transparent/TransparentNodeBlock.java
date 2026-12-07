package mods.eln.node.transparent;

import mods.eln.node.NodeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * The block of one transparent-node device (1.12: one shared TransparentNodeBlock; 26.x: one block per device, all of
 * this class, for per-device models, drops and names). The device's node is a TransparentNode; ghosts make up the
 * rest of a multiblock.
 */
public class TransparentNodeBlock extends NodeBlock {
    public final TransparentNodeDescriptor descriptor;

    public TransparentNodeBlock(Properties properties, TransparentNodeDescriptor descriptor) {
        super(properties);
        this.descriptor = descriptor;
    }

    /** The state placed for a device facing FRONT (TransparentNodeItem); one without a front state: the default. */
    public BlockState stateForFront(mods.eln.misc.Direction front) {
        return defaultBlockState();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransparentNodeEntity(pos, state);
    }

    /**
     * The breaking player rides along to the node's removal (NodeBlockEntity.setRemoved -> TransparentNodeElement
     * .onBreakElement), so a device broken in creative doesn't drop, as a ghost block broken in creative (1.12
     * removedByPlayer; the later port dropped it whoever broke it).
     */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                                       net.minecraft.world.entity.player.Player player, boolean willHarvest,
                                       net.minecraft.world.level.material.FluidState fluid) {
        if (!level.isClientSide() && player instanceof net.minecraft.server.level.ServerPlayer sp
            && level.getBlockEntity(pos) instanceof TransparentNodeEntity be && be.getNode() instanceof TransparentNode n)
            n.removedByPlayer = sp;
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }
}
