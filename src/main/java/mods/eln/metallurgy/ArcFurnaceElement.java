package mods.eln.metallurgy;

import mods.eln.i18n.I18N;
import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.misc.Utils;
import mods.eln.node.NodeBase;
import mods.eln.node.NodePeriodicPublishProcess;
import mods.eln.node.transparent.TransparentNode;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.node.transparent.TransparentNodeElement;
import mods.eln.node.transparent.TransparentNodeElementInventory;
import mods.eln.sim.ElectricalLoad;
import mods.eln.sim.IProcess;
import mods.eln.sim.ThermalLoad;
import mods.eln.sim.mna.misc.MnaConst;
import mods.eln.sim.mna.component.Resistor;
import mods.eln.sim.nbt.NbtElectricalLoad;
import mods.eln.sim.process.destruct.Failure;
import mods.eln.sim.process.destruct.VoltageStateWatchDog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ArcFurnaceDescriptor: the arc is a resistor, struck (Unom^2/Pnom) only while there is pig iron, an electrode and room
 * for the steel, open otherwise; the energy it takes moves the melt on, JOULES_PER_STEEL an ingot.
 */
public class ArcFurnaceElement extends TransparentNodeElement {
    public static final int IRON_SLOT = 0, ELECTRODE_SLOT = 1, STEEL_SLOT = 2;
    public final ArcFurnaceDescriptor desc;
    final NbtElectricalLoad load = new NbtElectricalLoad("load");
    public final Resistor arc = new Resistor(load, null);
    public final TransparentNodeElementInventory inventory = new Inventory(this);
    /** 0..1 through the pig iron now melting. */
    public double progress;
    boolean struck;

    public ArcFurnaceElement(TransparentNode node, TransparentNodeDescriptor d) {
        super(node, d);
        desc = (ArcFurnaceDescriptor) d;
        electricalLoadList.add(load);
        electricalComponentList.add(arc);
        slowProcessList.add(new Melt());
        slowProcessList.add(new NodePeriodicPublishProcess(node, 2, 1));
        slowProcessList.add(new VoltageStateWatchDog().set(load).setUNominal(desc.nominalU).set(new Failure(this).machine()));
    }

    /** Pig iron and electrodes in from the top and sides, steel out of the bottom. */
    final class Inventory extends TransparentNodeElementInventory {
        Inventory(TransparentNodeElement e) {
            super(3, 64, e);
        }

        @Override
        public int[] getAccessibleSlotsFromSide(int side) {
            return Direction.fromIntMinecraftSide(side) == Direction.YN ? new int[]{STEEL_SLOT} : new int[]{IRON_SLOT, ELECTRODE_SLOT};
        }

        @Override
        public boolean canInsertItem(int slot, ItemStack stack, int side) {
            return (slot == IRON_SLOT && stack.is(Metallurgy.PIG_IRON.get())) || (slot == ELECTRODE_SLOT && stack.is(Metallurgy.GRAPHITE_ELECTRODE.get()));
        }

        @Override
        public boolean canExtractItem(int slot, ItemStack stack, int side) {
            return slot == STEEL_SLOT;
        }
    }

    boolean canMelt() {
        ItemStack iron = inventory.getItem(IRON_SLOT), electrode = inventory.getItem(ELECTRODE_SLOT), steel = inventory.getItem(STEEL_SLOT);
        return iron.is(Metallurgy.PIG_IRON.get()) && electrode.is(Metallurgy.GRAPHITE_ELECTRODE.get())
            && (steel.isEmpty() || (steel.is(Metallurgy.STEEL_INGOT.get()) && steel.getCount() < steel.getMaxStackSize()));
    }

    void strike(boolean on) {
        if (on == struck) return;
        struck = on;
        arc.setR(on ? desc.resistorR : MnaConst.highImpedance);
        needPublish();
    }

    final class Melt implements IProcess {
        @Override
        public void process(double time) {
            boolean can = canMelt();
            if (can && struck) {
                progress += arc.getP() * time / desc.joulesPerSteel;
                if (progress >= 1) {
                    progress = 0;
                    inventory.getItem(IRON_SLOT).shrink(1);
                    ItemStack electrode = inventory.getItem(ELECTRODE_SLOT);
                    if (electrode.getDamageValue() + 1 >= electrode.getMaxDamage()) inventory.setItem(ELECTRODE_SLOT, ItemStack.EMPTY);
                    else electrode.setDamageValue(electrode.getDamageValue() + 1);
                    ItemStack steel = inventory.getItem(STEEL_SLOT);
                    if (steel.isEmpty()) inventory.setItem(STEEL_SLOT, new ItemStack(Metallurgy.STEEL_INGOT.get()));
                    else steel.grow(1);
                    inventory.setChanged();
                    needPublish();
                    can = canMelt();
                }
            }
            strike(can);
        }
    }

    @Override
    public void initialize() {
        desc.cable.applyTo(load);
        struck = canMelt();
        arc.setR(struck ? desc.resistorR : MnaConst.highImpedance);
        connect();
    }

    @Override
    public ElectricalLoad getElectricalLoad(Direction side, LRDU lrdu) {
        return load;
    }

    @Override
    public ThermalLoad getThermalLoad(Direction side, LRDU lrdu) {
        return null;
    }

    /** Power on the two flanks' terminal plates. */
    @Override
    public int getConnectionMask(Direction side, LRDU lrdu) {
        if (lrdu == LRDU.Down && (side == front.left() || side == front.right())) return NodeBase.maskElectricalPower;
        return 0;
    }

    @Override
    public String multiMeterString(Direction side) {
        return Utils.plotUIP(load.getU(), load.getCurrent());
    }

    @Override
    public String thermoMeterString(Direction side) {
        return "";
    }

    @Override
    public boolean onBlockActivated(Player player, Direction side, float vx, float vy, float vz) {
        return false;
    }

    @Override
    public boolean hasGui() {
        return true;
    }

    @Override
    public Container getInventory() {
        return inventory;
    }

    @Override
    public void inventoryChange(Container inv) {
        super.inventoryChange(inv);
        needPublish();
    }

    @Override
    public void networkSerialize(DataOutputStream stream) {
        super.networkSerialize(stream);
        try {
            stream.writeFloat((float) progress);
            stream.writeFloat(struck ? (float) (arc.getP() / desc.joulesPerSteel) : 0f);
            stream.writeFloat((float) load.getU());
            stream.writeFloat((float) arc.getP());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        super.writeToNBT(nbt);
        nbt.putDouble("progress", progress);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        super.readFromNBT(nbt);
        progress = mods.eln.compat.Nbt.getDoubleOr(nbt, "progress", 0);
    }

    @Override
    public Map<String, String> getWaila() {
        Map<String, String> info = new LinkedHashMap<>();
        info.put(I18N.tr("Power"), Utils.plotPower("", arc.getP()));
        info.put(I18N.tr("Progress"), String.format("%.0f%%", progress * 100));
        ItemStack e = inventory.getItem(ELECTRODE_SLOT);
        info.put(I18N.tr("Electrode"), e.isEmpty() ? I18N.tr("none") : (e.getMaxDamage() - e.getDamageValue()) + " / " + e.getMaxDamage());
        return info;
    }
}
