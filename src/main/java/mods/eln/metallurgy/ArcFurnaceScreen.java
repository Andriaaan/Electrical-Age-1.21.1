package mods.eln.metallurgy;

import mods.eln.client.gui.ElnScreen;
import mods.eln.gui.ElnNodeMenu;
import mods.eln.misc.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Electric arc furnace (layout gui/arc_furnace.json): pig iron, electrode, progress, steel; the supply. */
public class ArcFurnaceScreen extends ElnScreen {
    final ArcFurnaceRender render;

    public ArcFurnaceScreen(ElnNodeMenu menu, Inventory inventory, Component title, Object render) {
        super(menu, inventory, title);
        this.render = (ArcFurnaceRender) render;
    }

    @Override
    protected void init() {
        super.init();
        progress("process", () -> render.progress);
        gauge("supply", () -> render.voltage / render.desc.nominalU, () -> Component.literal(Utils.plotVolt("", render.voltage)
            + " / " + Utils.plotVolt("", render.desc.nominalU) + "  " + Utils.plotPower("", render.power)), 1.05, 1.2);
    }
}
