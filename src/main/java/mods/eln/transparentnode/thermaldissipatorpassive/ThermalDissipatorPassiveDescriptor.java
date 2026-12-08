package mods.eln.transparentnode.thermaldissipatorpassive;

import mods.eln.wiki.Guide;
import mods.eln.Eln;
import mods.eln.misc.Obj3D;
import mods.eln.misc.Obj3D.Obj3DPart;
import mods.eln.misc.Utils;
import mods.eln.misc.VoltageLevelColor;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.sim.ThermalLoad;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class ThermalDissipatorPassiveDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    public double thermalRs, thermalRp, thermalC;
    public Obj3D obj;
    Obj3DPart main;

    public ThermalDissipatorPassiveDescriptor(
        String name,
        Obj3D obj,
        double warmLimit, double coolLimit,
        double nominalP, double nominalT,
        double nominalTao, double nominalConnectionDrop
    ) {
        super(name, ThermalDissipatorPassiveElement.class, null);
        thermalC = nominalP * nominalTao / nominalT;
        thermalRp = nominalT / nominalP;
        thermalRs = nominalConnectionDrop / nominalP;
        this.coolLimit = coolLimit;
        this.warmLimit = warmLimit;
        this.nominalP = nominalP;
        this.nominalT = nominalT;
        Eln.simulator.checkThermalLoad(thermalRs, thermalRp, thermalC);
        this.obj = obj;
        if (obj != null) main = obj.getPart("main");

        voltageLevelColor = VoltageLevelColor.Thermal;
    }

    public double warmLimit, coolLimit;
    public double nominalP, nominalT;

    public void applyTo(ThermalLoad load) {
        load.set(thermalRs, thermalRp, thermalC);
    }

    public void setParent(net.minecraft.world.item.Item item, int damage) {
        super.setParent(item, damage);
        Data.addThermal(newItemStack());
    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer,
                               List list, boolean par4) {

        super.addInformation(itemStack, entityPlayer, list, par4);
        list.add(tr("Used to cool down turbines."));
        list.add(tr("Max. temperature: %1$°C", Utils.plotValue(warmLimit)));
        list.add(tr("Nominal usage:"));
        list.add("  " + tr("Temperature: %1$°C", Utils.plotValue(nominalT)));
        list.add("  " + tr("Cooling power: %1$W", Utils.plotValue(nominalP)));
    }


    public void draw() {
        if (main != null) main.draw();
    }


    // 26.x port: handleRenderType() removed (client rendering; redone in P3)

    // 26.x port: shouldUseRenderHelper() removed (client rendering; redone in P3)

    @Override
    public boolean hasItemDraw() {
        return true;
    }

    @Override
    public void drawItem(boolean entity) {
        draw();

    }

    /** The mini-guide: cooling and limits, faces. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .row(tr("Cooling power"), tr("%1$ at %2$", Utils.plotPower(nominalP).trim(), Guide.tc(nominalT)))
            .overheats(warmLimit)
            .connection()
            .text(tr("Heat: any of its four sides; put it against a turbine's cold side or anything that runs hot."))
            .works()
            .text(tr("It gives heat to the air; the hotter it is, the more it gives. Above its highest temperature it breaks."));
    }
}
