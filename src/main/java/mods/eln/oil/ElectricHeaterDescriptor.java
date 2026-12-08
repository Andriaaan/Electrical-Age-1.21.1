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
 * 26.x (notes/oil): the electric heater. A resistor whose whole power goes to its thermal face (the back); heat a
 * boiler or a fractionating column with it. Resistive heating is 100% efficient, but electricity -> heat -> steam ->
 * turbine is Carnot-limited, so it never breaks even. It has a regulator slot (on/off or analog) and a set point; without one it heats at full power, and with nothing to heat it burns above 800 °C.
 * Placeholder model: the large rheostat's dissipator.
 */
public class ElectricHeaterDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    final double nominalU, nominalP, resistorR;
    final ElectricalCableDescriptor cable;
    final Obj3D obj;

    public ElectricHeaterDescriptor(String name, double nominalU, double nominalP, ElectricalCableDescriptor cable, String model) {
        super(name, ElectricHeaterElement.class, ElectricHeaterRender.class);
        this.nominalU = nominalU;
        this.nominalP = nominalP;
        this.resistorR = nominalU * nominalU / nominalP;
        this.cable = cable;
        this.obj = Eln.obj.getObj(model);
        voltageLevelColor = ElectricalCableDescriptor.voltageLevelColorOf(cable);
        cableTerminals = mods.eln.cable.CableTerminals.FLANKS;   // tools/models/electricheater.py terminal plates
    }

    void draw() {
        if (obj != null) for (String part : new String[]{"main", "dissipator", "body"}) {
            var p = obj.getPart(part);
            if (p != null) p.draw();
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, net.minecraft.world.entity.player.Player player, List list, boolean adv) {
        super.addInformation(stack, player, list, adv);
        list.add(mods.eln.i18n.I18N.tr("%1$ V, %2$ W of heat out of its back (thermal)", String.format("%.0f", nominalU), String.format("%.0f", nominalP)));
    }

    /** The mini-guide: ratings, terminals and the thermal face. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .voltage(nominalU)
            .power(nominalP)
            .row(tr("Resistance"), mods.eln.misc.Utils.plotOhm(resistorR))
            .burnsOut(nominalU)
            .overheats(800)
            .connection()
            .text(tr("Power: the left and right sides."))
            .text(tr("Heat: out of its back only; put the back against a boiler or a column base."))
            .works()
            .text(tr("All its power becomes heat. Without a regulator in its slot it heats at full power."))
            .text(tr("With a regulator it holds the set temperature; with nothing to heat it burns out."));
    }
}
