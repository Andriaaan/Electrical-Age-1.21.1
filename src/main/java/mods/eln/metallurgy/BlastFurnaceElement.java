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
import mods.eln.sim.mna.component.Resistor;
import mods.eln.sim.nbt.NbtElectricalLoad;
import mods.eln.sim.nbt.NbtThermalLoad;
import mods.eln.sim.process.destruct.Failure;
import mods.eln.sim.process.destruct.VoltageStateWatchDog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BlastFurnaceDescriptor: a hearth (thermal load, not connectable) heated by burning coke at a rate set by the blower's
 * power (a resistor on the front terminal; the natural draft without it); iron melts above SMELT_C; the shell is
 * checked every second, and above LINING_C it loses a brick every LINING_SECONDS.
 */
public class BlastFurnaceElement extends TransparentNodeElement {
    public static final int ORE_SLOT = 0, COKE_SLOT = 1, FLUX_SLOT = 2, IRON_SLOT = 3, SLAG_SLOT = 4;
    static final TagKey<Item> IRON_DUST = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dusts/iron"));
    final BlastFurnaceDescriptor desc;
    final NbtElectricalLoad load = new NbtElectricalLoad("load");
    final Resistor blower = new Resistor(load, null);
    public final NbtThermalLoad hearth = new NbtThermalLoad("hearth");
    public final TransparentNodeElementInventory inventory = new Inventory(this);
    /** Heat (J) left in the coke now burning; progress 0..1 through the ore now melting; pig iron made on this flux. */
    public double burnLeft, progress;
    public int ironOnFlux;
    /** Shell faults at the last check (-1: not checked yet); seconds above LINING_C. */
    public int faults = -1;
    double checkIn, overheat;
    double rate;

    public BlastFurnaceElement(TransparentNode node, TransparentNodeDescriptor d) {
        super(node, d);
        desc = (BlastFurnaceDescriptor) d;
        electricalLoadList.add(load);
        electricalComponentList.add(blower);
        thermalLoadList.add(hearth);
        thermalFastProcessList.add(new Burn());
        slowProcessList.add(new Smelt());
        slowProcessList.add(new NodePeriodicPublishProcess(node, 2, 1));
        slowProcessList.add(new VoltageStateWatchDog().set(load).setUNominal(desc.nominalU).set(new Failure(this).machine()));
    }

    public static boolean isOre(ItemStack s) {
        return s.is(net.neoforged.neoforge.common.Tags.Items.ORES_IRON) || s.is(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS_IRON)
            || s.is(IRON_DUST);
    }

    public static boolean isFlux(ItemStack s) {
        return s.is(Items.CALCITE) || s.is(Items.DIORITE);
    }

    /** Ore, coke and flux in on any face, pig iron and slag out (only the hearth's face is open). */
    static final class Inventory extends TransparentNodeElementInventory {
        Inventory(TransparentNodeElement e) {
            super(5, 64, e);
        }

        @Override
        public int[] getAccessibleSlotsFromSide(int side) {
            return new int[]{ORE_SLOT, COKE_SLOT, FLUX_SLOT, IRON_SLOT, SLAG_SLOT};
        }

        @Override
        public boolean canInsertItem(int slot, ItemStack stack, int side) {
            return switch (slot) {
                case ORE_SLOT -> isOre(stack);
                case COKE_SLOT -> stack.is(Metallurgy.COKE.get());
                case FLUX_SLOT -> isFlux(stack);
                default -> false;
            };
        }

        @Override
        public boolean canExtractItem(int slot, ItemStack stack, int side) {
            return slot == IRON_SLOT || slot == SLAG_SLOT;
        }
    }

    /** 0..~1.3: the blower's power over its nominal, or the natural draft when that is more. */
    public double blast() {
        return Math.max(BlastFurnaceDescriptor.DRAFT, Math.min(1.3, blower.getP() / desc.nominalP));
    }

    /** The fire: takes a coke when the last is spent (only with the shell whole), heats the hearth while it burns. */
    final class Burn implements IProcess {
        @Override
        public void process(double time) {
            if (burnLeft <= 0) {
                ItemStack coke = inventory.getItem(COKE_SLOT);
                if (faults != 0 || !coke.is(Metallurgy.COKE.get())) return;
                coke.shrink(1);
                inventory.setChanged();
                burnLeft += BlastFurnaceDescriptor.COKE_J;
            }
            double e = Math.min(burnLeft, blast() * BlastFurnaceDescriptor.HEAT_W * time);
            burnLeft -= e;
            hearth.moveEnergyTo(e);
        }
    }

    final class Smelt implements IProcess {
        @Override
        public void process(double time) {
            checkIn -= time;
            if (checkIn <= 0 || faults < 0) {
                checkIn = 1;
                int f = shell().count();
                if (f != faults) needPublish();
                faults = f;
            }
            lining(time);
            ItemStack ore = inventory.getItem(ORE_SLOT), flux = inventory.getItem(FLUX_SLOT);
            double r = faults == 0 && isOre(ore) && (ironOnFlux > 0 || isFlux(flux)) && room(IRON_SLOT, Metallurgy.PIG_IRON.get())
                && room(SLAG_SLOT, Metallurgy.SLAG.get())
                ? Math.max(0, Math.min(1.25, (hearth.Tc - BlastFurnaceDescriptor.SMELT_C) / BlastFurnaceDescriptor.SMELT_SPAN)) : 0;
            if (Math.abs(r - rate) > 0.05 || (r == 0) != (rate == 0)) needPublish();
            rate = r;
            if (r <= 0) return;
            progress += time * r / BlastFurnaceDescriptor.SECONDS_PER_IRON;
            if (progress < 1) return;
            progress = 0;
            ore.shrink(1);
            if (ironOnFlux == 0) {
                flux.shrink(1);
                ironOnFlux = BlastFurnaceDescriptor.IRON_PER_FLUX;
                put(SLAG_SLOT, Metallurgy.SLAG.get());
            }
            ironOnFlux--;
            put(IRON_SLOT, Metallurgy.PIG_IRON.get());
            inventory.setChanged();
            needPublish();
        }
    }

    /** Too hot: a shell brick burns through every LINING_SECONDS (the one nearest the hearth first). */
    void lining(double time) {
        if (hearth.Tc <= BlastFurnaceDescriptor.LINING_C) {
            overheat = 0;
            return;
        }
        overheat += time;
        if (overheat < BlastFurnaceDescriptor.LINING_SECONDS) return;
        overheat = 0;
        BlockPos centre = node.coordonate.pos().relative(front.toEnumFacing().getOpposite());
        var bricks = Metallurgy.REFRACTORY_BRICKS.get();
        for (int dy = 0; dy <= 3; dy++)
            for (BlockPos p : new BlockPos[]{centre.offset(0, dy, -1), centre.offset(0, dy, 1), centre.offset(-1, dy, 0), centre.offset(1, dy, 0)})
                if (world().getBlockState(p).is(bricks)) {
                    world().destroyBlock(p, false);
                    faults = -1;
                    return;
                }
    }

    BrickShell.Faults shell() {
        return BrickShell.blastFurnace(world(), node.coordonate.pos(), front.toEnumFacing());
    }

    boolean room(int slot, Item item) {
        ItemStack s = inventory.getItem(slot);
        return s.isEmpty() || (s.is(item) && s.getCount() < s.getMaxStackSize());
    }

    void put(int slot, Item item) {
        ItemStack s = inventory.getItem(slot);
        if (s.isEmpty()) inventory.setItem(slot, new ItemStack(item));
        else s.grow(1);
    }

    @Override
    public void initialize() {
        desc.cable.applyTo(load);
        blower.setR(desc.resistorR);
        hearth.set(0.01, BlastFurnaceDescriptor.HEARTH_RP, BlastFurnaceDescriptor.HEARTH_C);
        connect();
    }

    @Override
    public ElectricalLoad getElectricalLoad(Direction side, LRDU lrdu) {
        return load;
    }

    @Override
    public ThermalLoad getThermalLoad(Direction side, LRDU lrdu) {
        return hearth;
    }

    /** Power on the front's terminal plate; the other faces are in the brick shell. */
    @Override
    public int getConnectionMask(Direction side, LRDU lrdu) {
        if (lrdu == LRDU.Down && side == front) return NodeBase.maskElectricalPower;
        return 0;
    }

    @Override
    public String multiMeterString(Direction side) {
        return Utils.plotUIP(load.getU(), load.getCurrent());
    }

    @Override
    public String thermoMeterString(Direction side) {
        return Utils.plotCelsius("T: ", hearth.Tc);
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
            stream.writeFloat((float) (rate / BlastFurnaceDescriptor.SECONDS_PER_IRON));
            stream.writeFloat((float) hearth.Tc);
            stream.writeFloat((float) blast());
            stream.writeFloat((float) load.getU());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        super.writeToNBT(nbt);
        nbt.putDouble("progress", progress);
        nbt.putDouble("burnLeft", burnLeft);
        nbt.putInt("ironOnFlux", ironOnFlux);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        super.readFromNBT(nbt);
        progress = mods.eln.compat.Nbt.getDoubleOr(nbt, "progress", 0);
        burnLeft = mods.eln.compat.Nbt.getDoubleOr(nbt, "burnLeft", 0);
        ironOnFlux = mods.eln.compat.Nbt.getIntOr(nbt, "ironOnFlux", 0);
    }

    @Override
    public Map<String, String> getWaila() {
        Map<String, String> info = new LinkedHashMap<>();
        info.put(I18N.tr("Shell"), faults == 0 ? I18N.tr("complete") : I18N.tr("%1$ blocks wrong", Math.max(0, faults)));
        info.put(I18N.tr("Temperature"), Utils.plotCelsius("", hearth.Tc));
        info.put(I18N.tr("Blast"), String.format("%.0f%%", blast() * 100));
        info.put(I18N.tr("Progress"), String.format("%.0f%%", progress * 100));
        return info;
    }
}
