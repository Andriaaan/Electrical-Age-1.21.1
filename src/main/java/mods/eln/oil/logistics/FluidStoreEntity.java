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
 * A block's tank of one liquid (fuel barrel, storage tank): saved, kept on the item when broken (data component
 * eln:fluid, loot copy_components), and sent to clients for the level display at most every {@link #SYNC_TICKS} ticks.
 */
public abstract class FluidStoreEntity extends BlockEntity {
    public static final int SYNC_TICKS = 4;

    public final FluidTank tank;
    private boolean syncDue;

    protected FluidStoreEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state);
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

    /** Tell the player what a tank holds (name: the store's English name, translated on the client). */
    public static void tell(net.minecraft.world.entity.player.Player player, net.neoforged.neoforge.fluids.capability.templates.FluidTank tank, String name) {
        var f = tank.getFluid();
        player.displayClientMessage(f.isEmpty()
            ? mods.eln.i18n.I18N.msg("%s: empty, %s L", mods.eln.i18n.I18N.reason(name), tank.getCapacity())
            : mods.eln.i18n.I18N.msg("%s: %s / %s L of %s", mods.eln.i18n.I18N.reason(name), f.getAmount(), tank.getCapacity(), f.getHoverName()), true);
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
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
        cap();
    }

    /** No more than the capacity: a stackable fuel tank of the first version (64000) loads as a barrel (256). */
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
        if (!tank.isEmpty()) components.set(FuelLogistics.FLUID.get(), SimpleFluidContent.copyOf(tank.getFluid()));
    }

    /** Placed: the item's contents fill the tank. */
    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput components) {
        super.applyImplicitComponents(components);
        tank.setFluid(components.getOrDefault(FuelLogistics.FLUID.get(), SimpleFluidContent.EMPTY).copy());
        cap();
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("tank");
    }
}
