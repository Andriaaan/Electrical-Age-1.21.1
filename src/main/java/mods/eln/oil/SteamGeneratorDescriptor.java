package mods.eln.oil;

import mods.eln.wiki.Guide;
import static mods.eln.i18n.I18N.tr;
import mods.eln.Eln;
import mods.eln.misc.Obj3D;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 26.x (Baughn, oil thread): the small steam turbine, a turbine with its generator built in that puts out 50 or 200 V
 * like the old heat turbine, which it replaces as early-game power (coal -> heat furnace -> boiler -> this). It turns
 * what steam it gets into electricity at {@link #EFFICIENCY} of steam's heat value (2.257 J/mB), up to its nominal
 * power; the stock shaft Steam Turbine (7,200 mB/s) stays for big plants. Model: tools/models/steamturbine.py.
 */
public class SteamGeneratorDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    /** Electric out per steam heat in: low-pressure steam at ~100 C, generous for the game (Carnot ~21%). */
    public static final double EFFICIENCY = 0.40;
    /** The tank holds this many seconds of nominal steam; the output follows the tank with this time constant. */
    public static final double TANK_SECONDS = 2, RESPONSE_SECONDS = 1;

    final double nominalU, nominalP, maxU;
    final ElectricalCableDescriptor cable;
    final Obj3D obj;

    public SteamGeneratorDescriptor(String name, double nominalU, double nominalP, ElectricalCableDescriptor cable, String model) {
        super(name, SteamGeneratorElement.class, SteamGeneratorRender.class);
        this.nominalU = nominalU;
        this.nominalP = nominalP;
        this.maxU = nominalU * 1.05;
        this.cable = cable;
        this.obj = Eln.obj.getObj(model);
        voltageLevelColor = ElectricalCableDescriptor.voltageLevelColorOf(cable);
        cableTerminals = mods.eln.cable.CableTerminals.FRONT_AND_BACK; // terminal plates front and back (model)
    }

    /** Steam (mB/s) at nominal power. */
    public double nominalSteam() {
        return nominalP / (EFFICIENCY * mods.eln.fluid.FuelRegistry.INSTANCE.heatEnergyPerMilliBucket("steam"));
    }

    void draw() {
        draw(0);
    }

    /** The vent's outlet (model coordinates, front XN), from the model's .txt; null without a model. */
    float[] vent() {
        var p = obj == null ? null : obj.getPart("main");
        return p == null ? null : new float[]{p.getFloat("ventX"), p.getFloat("ventY"), p.getFloat("ventZ")};
    }

    /** The model, its rotor (shaft and coupling) turned `angle` degrees about the shaft. */
    void draw(float angle) {
        if (obj != null) {
            var p = obj.getPart("main");
            if (p != null) p.draw();
            var r = obj.getPart("rotor");
            if (r != null) r.draw(angle, 1, 0, 0);
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, net.minecraft.world.entity.player.Player player, List list, boolean adv) {
        super.addInformation(stack, player, list, adv);
        list.add(mods.eln.i18n.I18N.tr("Steam in (any side), %1$ V out (front and back)", String.format("%.0f", nominalU)));
        list.add(mods.eln.i18n.I18N.tr("Up to %1$ W from %2$ mB/s of steam", String.format("%.0f", nominalP), String.format("%.0f", nominalSteam())));
        list.add(mods.eln.i18n.I18N.tr("Might want a boiler with that."));   // (Baughn: the heat turbine gave way to steam, with no hint)
    }

    /** The mini-guide: ratings, terminals, steam needed. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .voltage(nominalU)
            .power(nominalP)
            .row(tr("Steam at nominal power"), Guide.mbs(nominalSteam()))
            .row(tr("Efficiency"), String.format("%.0f%%", EFFICIENCY * 100))
            .row(tr("Highest voltage"), mods.eln.misc.Utils.plotVolt(maxU))
            .row(tr("Breaks"), tr("above %1$% of its nominal speed (overspeed), when the load is lost", String.format("%.0f", SteamGeneratorElement.TRIP * 100)))
            .connection()
            .text(tr("Power: front and back, low on the block (the terminal plates), %1$ cable.", mods.eln.misc.Utils.plotVolt(nominalU)))
            .text(tr("Steam: by pipe on any side, or a boiler placed right on top of it."))
            .works()
            .text(tr("The governor holds the voltage; the steam it lets in follows the load."))
            .text(tr("Keep a load on it: with no load and a full boiler it speeds up and can fly apart."));
    }
}
