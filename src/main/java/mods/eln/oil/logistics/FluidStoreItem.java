package mods.eln.oil.logistics;

import mods.eln.i18n.I18N;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

import java.util.List;

/** A fuel barrel's or storage tank's item: what it holds, and its contents, in the tooltip. */
public class FluidStoreItem extends BlockItem {
    final List<String> lines;

    /** lines: English tooltip lines (I18N.tr literals). */
    public FluidStoreItem(Block block, Properties p, String... lines) {
        super(block, p);
        this.lines = List.of(lines);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        for (String l : lines) out.add(Component.literal(I18N.tr(l)));
        var f = stack.getOrDefault(FuelLogistics.FLUID.get(), SimpleFluidContent.EMPTY).copy();
        if (!f.isEmpty()) out.add(Component.literal(I18N.tr("Contains %1$ L of %2$", f.getAmount(), f.getHoverName().getString())));
    }
}
