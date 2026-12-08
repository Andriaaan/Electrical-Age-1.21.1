package mods.eln.oil.logistics;

import mods.eln.i18n.I18N;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** A fuel barrel's or storage tank's item: what it holds, and its contents, in the tooltip. */
public class FluidStoreItem extends BlockItem {
    final List<String> lines;
    final int oldLitres;

    /** oldLitres: the block entity's OLD_LITRES (for old items' contents); lines: English tooltip lines (I18N.tr literals). */
    public FluidStoreItem(Block block, Properties p, int oldLitres, String... lines) {
        super(block, p);
        this.oldLitres = oldLitres;
        this.lines = List.of(lines);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        for (String l : lines) out.add(Component.literal(I18N.tr(l)));
        var f = FluidStoreEntity.contents(stack, oldLitres);
        if (!f.isEmpty()) out.add(Component.literal(I18N.tr("Contains %1$ L of %2$", FluidStoreEntity.litres(f.getAmount()), f.getHoverName().getString())));
    }
}
