package mods.eln.oil.logistics;

import mods.eln.i18n.I18N;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * The fuel barrel: 32 buckets of one liquid (crude, a cut, water...). Buckets fill and empty it; pipes of any kind
 * reach it through the fluid capability on every side. It keeps its contents when broken; a gauge on each side shows
 * the level (client: FluidStoreRender).
 */
public class FuelBarrelBlock extends Block implements EntityBlock {
    static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public FuelBarrelBlock(Properties p) {
        super(p);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelBarrelEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                                                     net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        if (level.isClientSide() || type != FuelLogistics.FUEL_BARREL_ENTITY.get()) return null;
        return (l, p, s, be) -> ((FuelBarrelEntity) be).serverTick();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()))
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand shows what is in it. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelBarrelEntity be) {
            var f = be.tank.getFluid();
            player.displayClientMessage(f.isEmpty() ? I18N.msg("Fuel barrel: empty")
                : I18N.msg("Fuel barrel: %s / %s mB of %s", f.getAmount(), be.tank.getCapacity(), f.getHoverName()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FuelBarrelEntity be ? be.signal() : 0;
    }
}
