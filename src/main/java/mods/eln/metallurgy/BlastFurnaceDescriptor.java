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
 * The blast furnace's hearth: the controller of a 3x3, 4 high shell of refractory bricks (BrickShell.blastFurnace).
 * Coke burns in the hearth, blown by a built-in electric blower; above SMELT_C iron ore, raw iron or iron dust melts
 * into pig iron, the flux carrying the gangue off as slag. Model: tools/models/metallurgy.py (blastfurnace).
 */
public class BlastFurnaceDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    /** Heat of the fire at full blast (W), and with the blower off (natural draft, a fraction of it). */
    public static final double HEAT_W = 8000, DRAFT = 0.1;
    /** Heat in one coke (J): 75 s at full blast. */
    public static final double COKE_J = 6e5;
    /** The hearth: loss to the air (K/W: 1500 °C above the air at full blast) and heat capacity (J/K: ~1.5 min). */
    public static final double HEARTH_RP = 1500.0 / HEAT_W, HEARTH_C = 480;
    /** Iron melts from SMELT_C; at SMELT_C + SMELT_SPAN it makes one pig iron every SECONDS_PER_IRON. */
    public static final double SMELT_C = 1000, SMELT_SPAN = 400, SECONDS_PER_IRON = 20;
    /** Above LINING_C the lining wears: one shell brick burns through every LINING_SECONDS. */
    public static final double LINING_C = 1700, LINING_SECONDS = 20;
    /** One flux (calcite or diorite) takes the slag of this many pig iron. */
    public static final int IRON_PER_FLUX = 4;

    public final double nominalU, nominalP, resistorR;
    public final ElectricalCableDescriptor cable;
    final Obj3D obj;

    public BlastFurnaceDescriptor(String name, double nominalU, double nominalP, ElectricalCableDescriptor cable, String model) {
        super(name, BlastFurnaceElement.class, BlastFurnaceRender.class);
        this.nominalU = nominalU;
        this.nominalP = nominalP;
        this.resistorR = nominalU * nominalU / nominalP;
        this.cable = cable;
        obj = Eln.obj.getObj(model);
        voltageLevelColor = ElectricalCableDescriptor.voltageLevelColorOf(cable);
        cableTerminals = mods.eln.cable.CableTerminals.FRONT;   // the blower's terminal plate, tools/models/metallurgy.py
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
        list.add(tr("The hearth of a 3x3, 4 high refractory brick furnace"));
        list.add(tr("Iron ore, coke and flux in; pig iron and slag out"));
        list.add(tr("Nominal voltage: %1$V", (int) nominalU));
        list.add(tr("Blower power: %1$W", (int) nominalP));
    }

    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .row(tr("Blower"), tr("%1$ V, %2$ W", (int) nominalU, (int) nominalP))
            .row(tr("Hearth at full blast"), Guide.tc(HEAT_W * HEARTH_RP))
            .row(tr("Iron melts from"), Guide.tc(SMELT_C))
            .row(tr("Lining burns through above"), Guide.tc(LINING_C))
            .row(tr("Pig iron"), tr("1 per ore, every %1$ s at %2$", String.format("%.0f", SECONDS_PER_IRON), Guide.tc(SMELT_C + SMELT_SPAN)))
            .row(tr("Coke"), tr("%1$ s of full blast each", String.format("%.0f", COKE_J / HEAT_W)))
            .row(tr("Flux"), tr("1 calcite or diorite per %1$ pig iron, 1 slag", IRON_PER_FLUX))
            .row(tr("Shell"), tr("31 refractory bricks blocks, hollow middle column"))
            .connection()
            .text(tr("Build a 3x3 tower of refractory bricks 4 high, with the middle column empty and open at the top. The hearth replaces the middle brick of the bottom row of one face, facing out."))
            .text(tr("Power: a %1$ V cable to the terminal plate on its front.", (int) nominalU))
            .text(tr("Hoppers and pipes: ore, coke and flux go into their slots, pig iron and slag come out."))
            .works()
            .text(tr("Coke burns in the hearth; the blower makes it burn hot. Without power the fire only smoulders and nothing melts."))
            .text(tr("Above %1$ the iron melts, faster the hotter it is. Pig iron goes on to the arc furnace to become steel.", Guide.tc(SMELT_C)))
            .text(tr("Too much voltage on the blower overheats the hearth: above %1$ it burns through its bricks one by one.", Guide.tc(LINING_C)));
    }
}
