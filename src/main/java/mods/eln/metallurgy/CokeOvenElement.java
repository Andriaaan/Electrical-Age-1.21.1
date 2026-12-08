package mods.eln.metallurgy;

import mods.eln.i18n.I18N;
import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.node.NodePeriodicPublishProcess;
import mods.eln.node.transparent.TransparentNode;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.node.transparent.TransparentNodeElement;
import mods.eln.node.transparent.TransparentNodeElementInventory;
import mods.eln.sim.ElectricalLoad;
import mods.eln.sim.IProcess;
import mods.eln.sim.ThermalLoad;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CokeOvenDescriptor: checks its brick shell every second; while it is whole and there is coal and room, bakes one coal
 * into one coke in SECONDS_PER_COKE. The progress is kept when the shell breaks or the coal runs out.
 */
public class CokeOvenElement extends TransparentNodeElement {
    public static final int COAL_SLOT = 0, COKE_SLOT = 1;
    final CokeOvenDescriptor desc;
    public final TransparentNodeElementInventory inventory = new Inventory(this);
    /** 0..1 through the coal being baked. */
    public double progress;
    /** Shell faults at the last check (-1: not checked yet). */
    public int faults = -1;
    double checkIn;
    boolean running;

    public CokeOvenElement(TransparentNode node, TransparentNodeDescriptor d) {
        super(node, d);
        desc = (CokeOvenDescriptor) d;
        slowProcessList.add(new NodePeriodicPublishProcess(node, 2, 1));
        slowProcessList.add(new Bake());
    }

    /** Coal in on any face, coke out on any face (only the door's face is open). */
    static final class Inventory extends TransparentNodeElementInventory {
        Inventory(TransparentNodeElement e) {
            super(2, 64, e);
        }

        @Override
        public int[] getAccessibleSlotsFromSide(int side) {
            return new int[]{COAL_SLOT, COKE_SLOT};
        }

        @Override
        public boolean canInsertItem(int slot, ItemStack stack, int side) {
            return slot == COAL_SLOT && stack.is(Items.COAL);
        }

        @Override
        public boolean canExtractItem(int slot, ItemStack stack, int side) {
            return slot == COKE_SLOT;
        }
    }

    final class Bake implements IProcess {
        @Override
        public void process(double time) {
            checkIn -= time;
            if (checkIn <= 0 || faults < 0) {
                checkIn = 1;
                int f = BrickShell.cokeOven(world(), node.coordonate.pos(), front.toEnumFacing()).count();
                if (f != faults) needPublish();
                faults = f;
            }
            ItemStack coal = inventory.getItem(COAL_SLOT), coke = inventory.getItem(COKE_SLOT);
            boolean run = faults == 0 && coal.is(Items.COAL)
                && (coke.isEmpty() || (coke.is(Metallurgy.COKE.get()) && coke.getCount() < coke.getMaxStackSize()));
            if (run != running) {
                running = run;
                needPublish();
            }
            if (!run) return;
            progress += time / CokeOvenDescriptor.SECONDS_PER_COKE;
            if (progress >= 1) {
                progress = 0;
                coal.shrink(1);
                if (coke.isEmpty()) inventory.setItem(COKE_SLOT, new ItemStack(Metallurgy.COKE.get()));
                else coke.grow(1);
                inventory.setChanged();
                needPublish();
            }
        }
    }

    @Override
    public void initialize() {
        connect();
    }

    @Override
    public ElectricalLoad getElectricalLoad(Direction side, LRDU lrdu) {
        return null;
    }

    @Override
    public ThermalLoad getThermalLoad(Direction side, LRDU lrdu) {
        return null;
    }

    @Override
    public int getConnectionMask(Direction side, LRDU lrdu) {
        return 0;
    }

    @Override
    public String multiMeterString(Direction side) {
        return "";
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
            stream.writeShort(Math.max(0, faults));
            stream.writeFloat((float) progress);
            stream.writeFloat(running ? (float) (1 / CokeOvenDescriptor.SECONDS_PER_COKE) : 0f);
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
        info.put(I18N.tr("Shell"), faults == 0 ? I18N.tr("complete") : I18N.tr("%1$ blocks wrong", Math.max(0, faults)));
        info.put(I18N.tr("Progress"), String.format("%.0f%%", progress * 100));
        return info;
    }
}
