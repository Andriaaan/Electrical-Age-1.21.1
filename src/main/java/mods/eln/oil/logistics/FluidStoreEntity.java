package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A block's tank of one liquid (fuel barrel, storage tank), in mB with 1 L = 1000 mB (a bucket is 1 L): saved, kept on
 * the item when broken (data component eln:liquid, loot copy_components), and sent to clients for the level display at
 * most every {@link #SYNC_TICKS} ticks. Saves and items from earlier builds are converted ({@link #fromOld}).
 */
public abstract class FluidStoreEntity extends BlockEntity {
    public static final int SYNC_TICKS = 4;
    public static final int MB_PER_L = 1000;
    /** Saves whose amounts are mB with 1 L = 1000 mB carry this "units" value. */
    static final int UNITS_MB = 1;

    public final FluidTank tank;
    final int oldLitres;
    private boolean syncDue;

    protected FluidStoreEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int oldLitres) {
        super(type, pos, state);
        this.oldLitres = oldLitres;
        tank = new FluidTank(capacity) {
            @Override
            protected void onContentsChanged() {
                changed();
            }
        };
    }

    void changed() {
        setChanged();
        syncDue = true;
        if (level != null && !level.isClientSide()) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    /** Server, each tick. */
    void serverTick() {
        if (syncDue && level.getGameTime() % SYNC_TICKS == 0) {
            syncDue = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * An amount saved by an earlier build, in mB now. The round-barrel build counted 1 mB as 1 L, so its amounts never
     * exceeded its capacity in litres (oldLitres: 256 a barrel, 5000 a tank) and are multiplied by 1000; anything larger
     * comes from the first build (stackable tanks), which counted real mB, and stays.
     */
    public static int fromOld(int amount, int oldLitres) {
        return amount <= oldLitres ? amount * MB_PER_L : amount;
    }

    /** A store item's contents in mB: eln:liquid, else the old eln:fluid converted. */
    public static net.neoforged.neoforge.fluids.FluidStack contents(net.minecraft.world.item.ItemStack stack, int oldLitres) {
        var now = stack.get(FuelLogistics.LIQUID.get());
        if (now != null) return now.copy();
        var old = stack.getOrDefault(FuelLogistics.FLUID.get(), SimpleFluidContent.EMPTY).copy();
        if (!old.isEmpty()) old.setAmount(fromOld(old.getAmount(), oldLitres));
        return old;
    }

    /** mB as litres: "256", "0.25". */
    public static String litres(int mB) {
        return new java.math.BigDecimal(mB).movePointLeft(3).stripTrailingZeros().toPlainString();
    }

    /** Tell the player what a tank holds (name: the store's English name, translated on the client). */
    public static void tell(net.minecraft.world.entity.player.Player player, net.neoforged.neoforge.fluids.capability.templates.FluidTank tank, String name) {
        var f = tank.getFluid();
        player.displayClientMessage(f.isEmpty()
            ? mods.eln.i18n.I18N.msg("%s: empty, %s L", mods.eln.i18n.I18N.reason(name), litres(tank.getCapacity()))
            : mods.eln.i18n.I18N.msg("%s: %s / %s L of %s", mods.eln.i18n.I18N.reason(name), litres(f.getAmount()), litres(tank.getCapacity()),
                f.getHoverName()), true);
    }

    /** How full, 0..1. */
    public float fill() {
        return tank.getCapacity() <= 0 ? 0 : Math.min(1f, (float) tank.getFluidAmount() / tank.getCapacity());
    }

    /** Comparator: 0 empty, 1 with anything in it, 15 full. */
    public static int signal(int amount, int capacity) {
        return amount <= 0 || capacity <= 0 ? 0 : 1 + (int) Math.floor(14.0 * amount / capacity);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("units", UNITS_MB);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
        if (tag.getInt("units") != UNITS_MB && !tank.isEmpty()) tank.getFluid().setAmount(fromOld(tank.getFluidAmount(), oldLitres));
        cap();
    }

    /** No more than the capacity (an old stackable tank's 64000 mB fit a barrel; more would not). */
    private void cap() {
        if (tank.getFluidAmount() > tank.getCapacity()) tank.getFluid().setAmount(tank.getCapacity());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag t = new CompoundTag();
        t.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Broken: the contents go with the item. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!tank.isEmpty()) components.set(FuelLogistics.LIQUID.get(), SimpleFluidContent.copyOf(tank.getFluid()));
    }

    /** Placed: the item's contents fill the tank. */
    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput components) {
        super.applyImplicitComponents(components);
        var now = components.get(FuelLogistics.LIQUID.get());
        var f = now != null ? now.copy() : components.getOrDefault(FuelLogistics.FLUID.get(), SimpleFluidContent.EMPTY).copy();
        if (now == null && !f.isEmpty()) f.setAmount(fromOld(f.getAmount(), oldLitres));
        tank.setFluid(f);
        cap();
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("tank");
    }
}
