package mods.eln.metallurgy;

import mods.eln.client.gui.ElnScreen;
import mods.eln.gui.ElnNodeMenu;
import mods.eln.misc.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static mods.eln.i18n.I18N.tr;

/** Blast furnace (layout gui/blast_furnace.json): ore, coke, flux, progress, pig iron, slag; the hearth and the blower. */
public class BlastFurnaceScreen extends ElnScreen {
    final BlastFurnaceRender render;
    /** The simulation's 0 in °C (PhysicalConstant.Tref, 20 °C). */
    static final double C0 = mods.eln.sim.PhysicalConstant.Tref - mods.eln.sim.PhysicalConstant.TCelsius;

    public BlastFurnaceScreen(ElnNodeMenu menu, Inventory inventory, Component title, Object render) {
        super(menu, inventory, title);
        this.render = (BlastFurnaceRender) render;
    }

    @Override
    protected void init() {
        super.init();
        progress("process", () -> render.progress);
        text("shell", () -> render.faults == 0 ? tr("Shell: complete") : tr("Shell: %1$ blocks wrong", render.faults));
        text("hearth", () -> tr("Hearth: %1$°C", (int) Math.round(render.temperature + C0))
            + (render.temperature >= BlastFurnaceDescriptor.SMELT_C ? "  " + tr("iron melting") : ""));
        gauge("blast", () -> render.blast, () -> Component.literal(tr("Blast: %1$%", (int) Math.round(render.blast * 100)) + "  "
            + Utils.plotVolt("", render.voltage)), 1.05, 1.2);
    }
}
