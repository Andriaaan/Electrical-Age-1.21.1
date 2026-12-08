package mods.eln.oil;

import mods.eln.wiki.Guide;
import static mods.eln.i18n.I18N.tr;
import mods.eln.Eln;
import mods.eln.misc.Obj3D;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 26.x (notes/oil): the boiler. Water piped in (Baughn: piped only), heat from EA's thermal network on any side
 * (electric heater, fuel heat furnace, heat furnace); above 100 °C the heat above boiling turns water into steam:
 * 175 J per mB of water (67.5 g: 20 -> 100 °C plus 2257 J/g), and 1 mB of water makes 67.5 mB of steam (design v2:
 * EA steam is 1 mg per mB). Steam is drawn off through the fluid capability (pipes) to EA's steam turbine.
 * Placeholder model: the electric furnace.
 */
public class BoilerDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    public static final double J_PER_MB_WATER = 175, STEAM_PER_WATER = 67.5, BOIL_C = 100;
    /** Bursts above burstPa; a built-in safety valve opens above valvePa (0: none). */
    public final double burstPa, valvePa;
    final Obj3D obj;

    /** The steel boiler: BoilerElement.BURST_PA, no valve of its own. */
    public BoilerDescriptor(String name, String model) {
        this(name, model, BoilerElement.BURST_PA, 0);
    }

    public BoilerDescriptor(String name, String model, double burstPa, double valvePa) {
        super(name, BoilerElement.class, BoilerRender.class);
        this.burstPa = burstPa;
        this.valvePa = valvePa;
        obj = Eln.obj.getObj(model);
    }

    /** A boiler may also stand on another EA device (a steam turbine: its dome port feeds the turbine's inlet below). */
    @Override
    public boolean isFloor(net.minecraft.world.level.block.Block below) {
        return super.isFloor(below) || below instanceof mods.eln.node.transparent.TransparentNodeBlock
            || below instanceof mods.eln.node.voxel.VoxelNodeBlock;   // (or on a pipe: its dome port feeds the pipe below)
    }

    void draw() {
        if (obj != null) for (String part : new String[]{"main", "body", "furnace"}) {
            var p = obj.getPart(part);
            if (p != null) p.draw();
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, net.minecraft.world.entity.player.Player player, List list, boolean adv) {
        super.addInformation(stack, player, list, adv);
        list.add(mods.eln.i18n.I18N.tr("Water in by pipe, heat in from a heater or furnace on a side, steam out by pipe"));
        list.add(mods.eln.i18n.I18N.tr("1 bucket of water + 175 kJ: 67.5 buckets of steam"));
        if (valvePa > 0) list.add(mods.eln.i18n.I18N.tr("Safety valve at %1$ bar, bursts at %2$ bar", String.format("%.0f", valvePa / 1e5), String.format("%.0f", burstPa / 1e5)));
    }

    /** The mini-guide: ratings from BoilerElement, ports, how to keep it safe. */
    @Override
    public void wikiLines(List<String> lines) {
        Guide g = new Guide(lines).data()
            .row(tr("Boils at"), Guide.celsius(BOIL_C))
            .row(tr("Working temperature"), valvePa > 0 ? tr("%1$ to %2$ (steam at 1 to 5 bar)", Guide.celsius(BOIL_C), Guide.celsius(150))
                : tr("%1$ to %2$ (steam at 1 to 15 bar)", Guide.celsius(BOIL_C), Guide.celsius(200)))
            .row(tr("Bursts and explodes above"), tr("%1$ bar", String.format("%.0f", burstPa / 1e5)));
        if (valvePa > 0) g.row(tr("Safety valve opens at"), tr("%1$ bar", String.format("%.0f", valvePa / 1e5)));
        g
            .row(tr("Shell breaks above"), Guide.tc(400))
            .row(tr("Steam"), tr("%1$ mB per mB of water, %2$ J per mB of water", String.format("%.1f", STEAM_PER_WATER), String.format("%.0f", J_PER_MB_WATER)))
            .connection()
            .text(tr("Heat: any of its four sides, against an electric heater's back or a furnace's back."))
            .text(tr("Water: by iron pipe into any port; an oil pump on water feeds it."))
            .text(tr("Steam: by pipe from a port, or straight down into a steam turbine placed under it."))
            .works()
            .text(tr("Above 100 °C the heat turns water into steam. If the steam has nowhere to go, the pressure rises."))
            .text(valvePa > 0 ? tr("An iron boiler for the early game: its safety valve blows off steam above %1$ bar, enough for the 50 V steam turbine. The steel boiler works at higher pressure.", String.format("%.0f", valvePa / 1e5))
                : tr("It has no safety valve: fit a pipe safety valve on the steam line. An iron pipe works to 10 bar and bursts at 40."))
            .text(tr("Never let it boil dry while it is being heated."));
    }
}
