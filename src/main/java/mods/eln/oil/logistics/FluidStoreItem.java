package mods.eln.oil.logistics;

import mods.eln.i18n.I18N;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** A fuel barrel's or storage tank's item: what it holds, and its contents, in the tooltip. */
public class FluidStoreItem extends BlockItem implements mods.eln.wiki.WikiInfo {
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

    /** The mini-guide: capacity, units, how it connects (the barrel and the tank). */
    @Override
    public void wikiLines(List<String> out) {
        boolean tank = this instanceof StorageTankItem;
        var g = new mods.eln.wiki.Guide(out).data()
            .row(I18N.tr("Capacity"), I18N.tr("%1$ L (%2$ mB)", oldLitres, String.format("%,d", (long) oldLitres * FluidStoreEntity.MB_PER_L)))
            .row(I18N.tr("Units"), I18N.tr("1 L = 1000 mB = 1 bucket"))
            .row(I18N.tr("Holds"), I18N.tr("one liquid at a time: crude, any fuel, water..."));
        if (tank) g.row(I18N.tr("Size"), I18N.tr("3 x 2 x 2 blocks, one tank"));
        g.connection()
            .text(I18N.tr("Fuel pipes and other mods' pipes connect to any side%1$.", tank ? I18N.tr(" of any of its blocks") : ""))
            .text(I18N.tr("Buckets: use a full bucket on it to pour in, an empty one to take out."))
            .works()
            .text(I18N.tr("The gauge on its side shows how full it is. Broken, it keeps its contents in the item."));
        if (tank) g.text(I18N.tr("It is placed from the block you point at: 3 ahead, 2 to the right, 2 up; it needs that space free. Breaking any block takes the whole tank."));
    }
}
