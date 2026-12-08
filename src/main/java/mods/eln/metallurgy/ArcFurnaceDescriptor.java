package mods.eln.metallurgy;

import mods.eln.Eln;
import mods.eln.misc.Obj3D;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor;
import mods.eln.wiki.Guide;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static mods.eln.i18n.I18N.tr;

/**
 * The electric arc furnace: a single block on 200 V. An arc from graphite electrodes melts pig iron and burns off its
 * excess carbon: one pig iron and JOULES_PER_STEEL make one steel ingot, wearing the electrode by one use. Model:
 * tools/models/metallurgy.py (arcfurnace).
 */
public class ArcFurnaceDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    /** Energy per steel ingot (J): 20 s at nominal power. */
    public final double joulesPerSteel;
    public final double nominalU, nominalP, resistorR;
    public final ElectricalCableDescriptor cable;
    final Obj3D obj;

    public ArcFurnaceDescriptor(String name, double nominalU, double nominalP, ElectricalCableDescriptor cable, String model) {
        super(name, ArcFurnaceElement.class, ArcFurnaceRender.class);
        this.nominalU = nominalU;
        this.nominalP = nominalP;
        this.resistorR = nominalU * nominalU / nominalP;
        this.joulesPerSteel = 20 * nominalP;
        this.cable = cable;
        obj = Eln.obj.getObj(model);
        voltageLevelColor = ElectricalCableDescriptor.voltageLevelColorOf(cable);
        cableTerminals = mods.eln.cable.CableTerminals.FLANKS;   // tools/models/metallurgy.py terminal plates
    }

    void draw() {
        if (obj != null) {
            var p = obj.getPart("main");
            if (p != null) p.draw();
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, net.minecraft.world.entity.player.Player player, List list, boolean adv) {
        super.addInformation(stack, player, list, adv);
        list.add(tr("Pig iron and a graphite electrode in, steel out"));
        list.add(tr("Nominal voltage: %1$V", (int) nominalU));
        list.add(tr("Nominal power: %1$W", (int) nominalP));
    }

    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .row(tr("Supply"), tr("%1$ V, %2$ W", (int) nominalU, (int) nominalP))
            .row(tr("Steel"), tr("1 per pig iron, %1$ kJ each (%2$ s at full power)", String.format("%.0f", joulesPerSteel / 1000),
                String.format("%.0f", joulesPerSteel / nominalP)))
            .row(tr("Electrode"), tr("%1$ steel ingots", Metallurgy.ELECTRODE_USES))
            .connection()
            .text(tr("Power: a %1$ V cable to the terminal plate on its left or right side.", (int) nominalU))
            .text(tr("Hoppers and pipes: pig iron and electrodes go in from the top and sides, steel comes out of the bottom."))
            .works()
            .text(tr("The arc only strikes with pig iron and an electrode inside; idle, it draws nothing."))
            .text(tr("Each steel ingot wears the electrode by one use; a worn-out electrode is gone. Electrodes are pressed from coke."))
            .text(tr("Steel builds the steam machines: the high-pressure boiler and the 200 V steam turbine."));
    }
}
