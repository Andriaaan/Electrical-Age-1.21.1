package mods.eln.metallurgy;

import mods.eln.client.gui.ElnScreen;
import mods.eln.gui.ElnNodeMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static mods.eln.i18n.I18N.tr;

/** Coke oven (layout gui/coke_oven.json): coal, progress, coke, and whether the shell is whole. */
public class CokeOvenScreen extends ElnScreen {
    final CokeOvenRender render;

    public CokeOvenScreen(ElnNodeMenu menu, Inventory inventory, Component title, Object render) {
        super(menu, inventory, title);
        this.render = (CokeOvenRender) render;
    }

    @Override
    protected void init() {
        super.init();
        progress("process", () -> render.progress);
        text("shell", () -> render.faults == 0 ? tr("Shell: complete") : tr("Shell: %1$ blocks wrong", render.faults));
    }
}
