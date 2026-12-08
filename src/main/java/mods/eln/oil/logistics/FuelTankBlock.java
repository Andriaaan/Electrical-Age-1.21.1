package mods.eln.oil.logistics;

import mods.eln.i18n.I18N;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * The fuel tank: 64 buckets a block, glass in a steel frame. Stacked, tanks make one column tank (FuelTankColumn: up to
 * 32 blocks, filled from the bottom, drained from the top); the frame joins up (block state up/down) and the liquid
 * shows through the glass (client: FluidStoreRender). Each block keeps its own share when broken.
 */
public class FuelTankBlock extends Block implements EntityBlock {
    public static final BooleanProperty UP = BlockStateProperties.UP, DOWN = BlockStateProperties.DOWN;

    public FuelTankBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(UP, false).setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(UP, DOWN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelTankEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != FuelLogistics.FUEL_TANK_ENTITY.get()) return null;
        return (l, p, s, be) -> ((FuelTankEntity) be).serverTick();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Level l = ctx.getLevel();
        BlockPos p = ctx.getClickedPos();
        return defaultBlockState().setValue(UP, l.getBlockState(p.above()).is(this)).setValue(DOWN, l.getBlockState(p.below()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction d, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (d == Direction.UP) return state.setValue(UP, other.is(this));
        if (d == Direction.DOWN) return state.setValue(DOWN, other.is(this));
        return state;
    }

    /** No glass between stacked tanks. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState other, Direction d) {
        return d.getAxis() == Direction.Axis.Y && other.is(this);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()))
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand shows the column's contents. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            var c = new FuelTankColumn(level, pos);
            var f = c.getFluidInTank(0);
            int blocks = c.blocks().size();
            player.displayClientMessage(f.isEmpty() ? I18N.msg("Fuel tank (%s blocks): empty", blocks)
                : I18N.msg("Fuel tank (%s blocks): %s / %s mB of %s", blocks, f.getAmount(), c.getTankCapacity(0), f.getHoverName()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return new FuelTankColumn(level, pos).signal();
    }
}
