package mods.eln.oil.logistics;

import mods.eln.i18n.I18N;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * The storage tank's item: placed, it builds the whole tank from the block the player points at, running the way they
 * look, 2 blocks wide to their right and 2 high, with the liquid it carries.
 */
public class StorageTankItem extends FluidStoreItem {
    public StorageTankItem(Block block, Properties p, int oldLitres, String... lines) {
        super(block, p, oldLitres, lines);
    }

    @Override
    public InteractionResult place(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos origin = ctx.getClickedPos();
        Direction f = ctx.getHorizontalDirection();
        StorageTankBlock block = (StorageTankBlock) getBlock();
        if (!ctx.canPlace() || !block.build(level, origin, f)) {
            if (!level.isClientSide() && ctx.getPlayer() != null)
                ctx.getPlayer().displayClientMessage(I18N.msg("No room for the tank: it takes 3 blocks ahead, 2 to the right, 2 up"), true);
            return InteractionResult.FAIL;
        }
        BlockPos c = origin.relative(f);
        if (level.getBlockEntity(c) instanceof StorageTankEntity be) be.applyComponentsFromItemStack(ctx.getItemInHand());
        var sound = block.defaultBlockState().getSoundType(level, c, ctx.getPlayer());
        level.playSound(ctx.getPlayer(), c, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8f);
        ctx.getItemInHand().consume(1, ctx.getPlayer());
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
