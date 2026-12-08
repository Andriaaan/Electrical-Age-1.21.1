package mods.eln.sixnode.thermalcable;

import mods.eln.wiki.Guide;
import mods.eln.Eln;
import mods.eln.cable.CableRenderDescriptor;
import mods.eln.misc.Utils;
import mods.eln.misc.VoltageLevelColor;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.sim.ThermalLoad;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class ThermalCableDescriptor extends SixNodeDescriptor implements mods.eln.wiki.WikiInfo {

    boolean addToDataEnabled = true;

    double thermalRp = 1, thermalRs = 1, thermalC = 1;

    double thermalWarmLimit, thermalCoolLimit;
    double thermalStdT, thermalStdPower;
    double thermalStdDrop, thermalStdLost;
    double thermalTao;

    String description = "todo cable";

    public CableRenderDescriptor render;

    public static final ThermalCableDescriptor[] list = new ThermalCableDescriptor[256];

    public ThermalCableDescriptor(String name,
                                  double thermalWarmLimit, double thermalCoolLimit,
                                  double thermalStdT, double thermalStdPower,
                                  double thermalStdDrop, double thermalStdLost,
                                  double thermalTao,
                                  CableRenderDescriptor render,
                                  String description) {
        super(name, ThermalCableElement.class, null);

        this.description = description;
        this.render = render;

        this.thermalWarmLimit = thermalWarmLimit;
        this.thermalCoolLimit = thermalCoolLimit;
        this.thermalStdT = thermalStdT;
        this.thermalStdPower = thermalStdPower;
        this.thermalStdDrop = thermalStdDrop;
        this.thermalStdLost = thermalStdLost;
        this.thermalTao = thermalTao;

        thermalRs = thermalStdDrop / 2 / thermalStdPower;
        thermalRp = thermalStdT / thermalStdLost;
        //thermalC = thermalTao / (thermalRs * 2) ;
        thermalC = Eln.simulator.getMinimalThermalC(thermalRs, thermalRp);
        if (!Eln.simulator.checkThermalLoad(thermalRs, thermalRp, thermalC)) {
            Utils.println("Bad thermalCable setup");   // (1.12 hung here; a log is enough)
        }
        voltageLevelColor = VoltageLevelColor.Thermal;
    }

    public void addToData(boolean enable) {
        this.addToDataEnabled = enable;
    }

    @Override
    public void setParent(Item item, int damage) {
        super.setParent(item, damage);
        if (addToDataEnabled) {
            Data.addWiring(newItemStack());
            Data.addThermal(newItemStack());
        }
    }

    public static ThermalCableDescriptor getDescriptorFrom(ItemStack itemStack) {
        Object o = Utils.getItemObject(itemStack);
        return o instanceof ThermalCableDescriptor ? (ThermalCableDescriptor) o : null;
    }

    /*
    static void setThermalLoadFrom(ItemStack itemStack, ThermalLoad thermalLoad) {
        if (Utils.isEmpty(itemStack) || itemStack.itemID != Eln.sixNodeBlock.blockID || (itemStack.getMetadata() & 0xFF) != Eln.electricalCableId) {
            thermalLoad.setHighImpedance();
        } else {
            ThermalCableDescriptor cableDescriptor = ThermalCableDescriptor.list[(itemStack.getMetadata() >> 8) & 0xFF];
            thermalLoad.Rp = cableDescriptor.thermalRp;
            thermalLoad.Rs = cableDescriptor.thermalRs;
            thermalLoad.C = cableDescriptor.thermalC;
        }
    }
    */
    /** For voxel thermal cables (CableNet): the limits and per-element constants. */
    public double warmLimit() {
        return thermalWarmLimit;
    }

    public double coolLimit() {
        return thermalCoolLimit;
    }

    public double rs() {
        return thermalRs;
    }

    public double rp() {
        return thermalRp;
    }

    public double c() {
        return thermalC;
    }

    public void setThermalLoad(ThermalLoad thermalLoad) {
        thermalLoad.Rp = thermalRp;
        thermalLoad.Rs = thermalRs;
        thermalLoad.C = thermalC;
    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer, List list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);

        list.add(tr("Max. temperature: %1$°C", Utils.plotValue(thermalWarmLimit)));
        list.add(tr("Serial resistance: %1$K/W", Utils.plotValue(thermalRs * 2)));
        list.add(tr("Parallel resistance: %1$K/W", Utils.plotValue(thermalRp)));
        list.add("");
        Collections.addAll(list, tr("Low serialized resistance\n => High conductivity.").split("\n"));
        Collections.addAll(list, tr("High parallel resistance\n => Low power dissipation.").split("\n"));
    }

    /** The mini-guide: limits, conduction, where it goes. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .overheats(thermalWarmLimit)
            .row(tr("Carries"), tr("about %1$ at a difference of %2$", Utils.plotPower(thermalStdPower).trim(), Guide.celsius(thermalStdT)))
            .row(tr("Thermal resistance per block"), tr("%1$ K/W", Utils.plotValue(thermalRs * 2)))
            .connection()
            .text(tr("It joins thermal sides: a heater's or furnace's back, a turbine's sides, a dissipator, a boiler."))
            .works()
            .text(tr("Heat flows from hot to cold along it; it loses a little to the air on the way."));
    }
}
