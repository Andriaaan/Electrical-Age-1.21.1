package mods.eln.item;

import mods.eln.wiki.Guide;
import mods.eln.Eln;
import mods.eln.misc.IConfigSharing;
import mods.eln.misc.Utils;
import mods.eln.misc.VoltageLevelColor;
import mods.eln.sim.mna.component.Resistor;
import mods.eln.sixnode.lampsocket.LampSocketType;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class LampDescriptor extends GenericItemUsingDamageDescriptorUpgrade implements IConfigSharing, mods.eln.wiki.WikiInfo {

    public enum Type {Incandescent, eco, LED}

    public double nominalP, nominalLight, nominalLife;
    public Type type;
    public LampSocketType socket;

    public double nominalU, minimalU;
    public double stableU, stableUNormalised, stableTime, vegetableGrowRate;

    /** The lifetime in hours (the server's nominalLife, s, when it shares its config; this one's until then). */
    double serverNominalLife;

    public LampDescriptor(
        String name, String iconName,
        Type type, LampSocketType socket,
        double nominalU, double nominalP, double nominalLight, double nominalLife,
        double vegetableGrowRate) {
        super(name);
        setDefaultIcon(iconName);
        this.type = type;
        this.socket = socket;
        this.nominalU = nominalU;
        this.nominalP = nominalP;
        this.nominalLight = nominalLight;
        this.nominalLife = nominalLife;
        this.serverNominalLife = nominalLife / 3600;
        this.vegetableGrowRate = vegetableGrowRate;

        switch (type) {
            case Incandescent:
                minimalU = nominalU * 0.5;
                break;

            case eco:
                stableUNormalised = 0.75;
                minimalU = nominalU * 0.5;
                stableU = nominalU * stableUNormalised;
                stableTime = 4;
                break;

            case LED:
                minimalU = nominalU * 0.75;
                break;

            default:
                break;
        }

        // 1.12 Eln.configShared (lamp life synced to clients): with the client in P3/P4
        voltageLevelColor = VoltageLevelColor.fromVoltage(nominalU);
    }

    @Override
    public void setParent(Item item, int damage) {
        super.setParent(item, damage);
        Data.addLight(newItemStack());
    }

    public double getR() {
        return nominalU * nominalU / nominalP;
    }

    public double getLifeInTag(ItemStack stack) {
        if (!mods.eln.generic.ItemNbt.has(stack))
            mods.eln.generic.ItemNbt.set(stack, getDefaultNBT());
        if (mods.eln.generic.ItemNbt.get(stack).contains("life"))
            return mods.eln.compat.Nbt.getDoubleOr(mods.eln.generic.ItemNbt.get(stack), "life", 0.0);
        return Utils.rand(0.75, 1.50);
    }

    public void setLifeInTag(ItemStack stack, double life) {
        if (!mods.eln.generic.ItemNbt.has(stack))
            mods.eln.generic.ItemNbt.set(stack, getDefaultNBT());
        mods.eln.generic.ItemNbt.edit(stack, t -> t.putDouble("life", life));
    }

    @Override
    public CompoundTag getDefaultNBT() {
        return new CompoundTag();
    }

    @Override
    public ItemStack newItemStack(int size) {
        return super.newItemStack(size);
    }

    public void applyTo(Resistor resistor) {
        resistor.setR(getR());
    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer, List list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);

        list.add(tr("Technology: %1$", type));
        list.add(tr("Range: %1$ blocks", (int) (nominalLight * 15)));
        list.add(tr("Power: %1$W", Utils.plotValue(nominalP)));
        list.add(tr("Resistance: %1$\u2126", Utils.plotValue(getR())));
        list.add(tr("Nominal lifetime: %1$h", String.format("%.0f", serverNominalLife)));
        if (!Utils.isEmpty(itemStack)) {
            if (!mods.eln.generic.ItemNbt.has(itemStack) || !mods.eln.generic.ItemNbt.get(itemStack).contains("life"))
                list.add(tr("Condition:") + " " + tr("New"));
            else if (getLifeInTag(itemStack) > 0.5)
                list.add(tr("Condition:") + " " + tr("Good"));
            else if (getLifeInTag(itemStack) > 0.2)
                list.add(tr("Condition:") + " " + tr("Used"));
            else if (getLifeInTag(itemStack) > 0.1)
                list.add(tr("Condition:") + " " + tr("End of life"));
            else
                list.add(tr("Condition:") + " " + tr("Bad"));
        }
    }

    @Override
    public void serializeConfig(DataOutputStream stream) throws IOException {
        stream.writeDouble(nominalLife);
    }

    @Override
    public void deserialize(DataInputStream stream) throws IOException {
        serverNominalLife = stream.readDouble() / 3600;   // (sent in seconds; 1.12 showed the seconds as hours)
    }

    /** The mini-guide: ratings, the voltages it lights and burns at (LampSocketProcess), its socket. */
    @Override
    public void wikiLines(List<String> lines) {
        Guide g = new Guide(lines).data()
            .voltage(nominalU)
            .power(nominalP)
            .row(tr("Lights from"), Utils.plotVolt(minimalU))
            .row(tr("Light range"), tr("%1$ blocks", (int) (nominalLight * 15)))
            .row(tr("Lifetime"), type == Type.LED && Eln.ledLampInfiniteLife ? tr("unlimited")
                : tr("%1$ h at nominal voltage", String.format("%.0f", serverNominalLife)))
            .row(tr("Wears fast above"), Utils.plotVolt(nominalU * Math.sqrt(1.21)))
            .row(tr("Blows at once above"), Utils.plotVolt(nominalU * Math.sqrt(3)))
            .row(tr("Socket"), socket == mods.eln.sixnode.lampsocket.LampSocketType.Tube ? tr("tube socket") : tr("bulb socket"));
        if (type == Type.eco) g.row(tr("Warm-up"), tr("%1$ s to full light", String.format("%.0f", stableTime)));
        g.connection()
            .text(tr("Put it in a lamp socket of its kind; the socket takes the power."))
            .works()
            .text(tr("Below its nominal voltage it gives less light; above it, more light but a shorter life."));
        if (type == Type.LED) g.text(tr("An LED lamp lasts the longest and needs the most even voltage."));
        if (vegetableGrowRate > 0) g.text(tr("Its light makes crops grow."));
    }
}
