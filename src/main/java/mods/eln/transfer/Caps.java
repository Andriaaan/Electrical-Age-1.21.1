package mods.eln.transfer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Bridges between EA's transactional handlers and the 1.21.1 capabilities (IFluidHandler, IItemHandler,
 * IEnergyStorage), both ways.
 * <ul>
 * <li>to*: EA handlers exposed as capabilities; each simulate/execute call is its own root transaction.</li>
 * <li>fluid/item/energy: a neighbour's capability seen as an EA handler. Other mods' handlers can't roll back, so a
 * transfer is simulated when made and executed when the outermost transaction commits (aborted ones leave the
 * neighbour alone).</li>
 * </ul>
 */
public final class Caps {
    private Caps() {
    }

    // ---- lookups ----

    @Nullable
    public static ResourceHandler<FluidResource> fluid(Level level, BlockPos pos, @Nullable Direction side) {
        IFluidHandler h = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        return h == null ? null : fromFluid(h);
    }

    @Nullable
    public static ResourceHandler<ItemResource> item(Level level, BlockPos pos, @Nullable Direction side) {
        IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return h == null ? null : fromItem(h);
    }

    @Nullable
    public static EnergyHandler energy(Level level, BlockPos pos, @Nullable Direction side) {
        IEnergyStorage h = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side);
        return h == null ? null : fromEnergy(h);
    }

    @Nullable
    public static EnergyHandler energy(ItemStack stack) {
        IEnergyStorage h = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return h == null ? null : fromEnergy(h);
    }

    // ---- EA -> capability ----

    @Nullable
    public static IFluidHandler toFluid(@Nullable ResourceHandler<FluidResource> h) {
        if (h == null) return null;
        if (h instanceof FromFluid f) return f.h;
        return new ToFluid(h);
    }

    @Nullable
    public static IItemHandler toItem(@Nullable ResourceHandler<ItemResource> h) {
        if (h == null) return null;
        if (h instanceof FromItem f) return f.h;
        return new ToItem(h);
    }

    @Nullable
    public static IEnergyStorage toEnergy(@Nullable EnergyHandler h) {
        if (h == null) return null;
        if (h instanceof FromEnergy f) return f.h;
        return new ToEnergy(h);
    }

    // ---- capability -> EA ----

    public static ResourceHandler<FluidResource> fromFluid(IFluidHandler h) {
        if (h instanceof ToFluid t) return t.h;
        return new FromFluid(h);
    }

    public static ResourceHandler<ItemResource> fromItem(IItemHandler h) {
        if (h instanceof ToItem t) return t.h;
        return new FromItem(h);
    }

    public static EnergyHandler fromEnergy(IEnergyStorage h) {
        if (h instanceof ToEnergy t) return t.h;
        return new FromEnergy(h);
    }

    /** Runs the action at the outermost commit; with no transaction, now. */
    private static void onCommit(TransactionContext tx, Runnable r) {
        if (tx instanceof Transaction t) t.addRootCommitAction(r);
        else r.run();
    }

    private record FromFluid(IFluidHandler h) implements ResourceHandler<FluidResource> {
        @Override
        public int size() {
            return h.getTanks();
        }

        @Override
        public FluidResource getResource(int index) {
            return FluidResource.of(h.getFluidInTank(index));
        }

        @Override
        public long getAmountAsLong(int index) {
            return h.getFluidInTank(index).getAmount();
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return h.getTankCapacity(index);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return h.isFluidValid(index, resource.toStack(1));
        }

        // IFluidHandler has no per-tank fill/drain: the index only filters
        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
            return insert(resource, amount, tx);
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
            return extract(resource, amount, tx);
        }

        @Override
        public int insert(FluidResource resource, int amount, TransactionContext tx) {
            if (resource.isEmpty() || amount <= 0) return 0;
            int n = h.fill(resource.toStack(amount), IFluidHandler.FluidAction.SIMULATE);
            if (n > 0) onCommit(tx, () -> h.fill(resource.toStack(n), IFluidHandler.FluidAction.EXECUTE));
            return n;
        }

        @Override
        public int extract(FluidResource resource, int amount, TransactionContext tx) {
            if (resource.isEmpty() || amount <= 0) return 0;
            int n = h.drain(resource.toStack(amount), IFluidHandler.FluidAction.SIMULATE).getAmount();
            if (n > 0) onCommit(tx, () -> h.drain(resource.toStack(n), IFluidHandler.FluidAction.EXECUTE));
            return n;
        }
    }

    private record FromItem(IItemHandler h) implements ResourceHandler<ItemResource> {
        @Override
        public int size() {
            return h.getSlots();
        }

        @Override
        public ItemResource getResource(int index) {
            return ItemResource.of(h.getStackInSlot(index));
        }

        @Override
        public long getAmountAsLong(int index) {
            return h.getStackInSlot(index).getCount();
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            int limit = h.getSlotLimit(index);
            return resource.isEmpty() ? limit : Math.min(limit, resource.getMaxStackSize());
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return h.isItemValid(index, resource.toStack(1));
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext tx) {
            if (resource.isEmpty() || amount <= 0) return 0;
            ItemStack left = h.insertItem(index, resource.toStack(amount), true);
            int n = amount - left.getCount();
            if (n > 0) onCommit(tx, () -> h.insertItem(index, resource.toStack(n), false));
            return n;
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext tx) {
            if (resource.isEmpty() || amount <= 0 || !resource.matches(h.getStackInSlot(index))) return 0;
            int n = h.extractItem(index, amount, true).getCount();
            if (n > 0) onCommit(tx, () -> h.extractItem(index, n, false));
            return n;
        }
    }

    private record FromEnergy(IEnergyStorage h) implements EnergyHandler {
        @Override
        public long getAmountAsLong() {
            return h.getEnergyStored();
        }

        @Override
        public long getCapacityAsLong() {
            return h.getMaxEnergyStored();
        }

        @Override
        public int insert(int amount, TransactionContext tx) {
            if (amount <= 0) return 0;
            int n = h.receiveEnergy(amount, true);
            if (n > 0) onCommit(tx, () -> h.receiveEnergy(n, false));
            return n;
        }

        @Override
        public int extract(int amount, TransactionContext tx) {
            if (amount <= 0) return 0;
            int n = h.extractEnergy(amount, true);
            if (n > 0) onCommit(tx, () -> h.extractEnergy(n, false));
            return n;
        }
    }

    /** An EA handler as a capability; from* hands the EA handler back instead of wrapping it again. */
    private static final class ToFluid implements IFluidHandler {
        final ResourceHandler<FluidResource> h;

        ToFluid(ResourceHandler<FluidResource> h) {
            this.h = h;
        }

        @Override
        public int getTanks() {
            return h.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return h.getResource(tank).toStack(h.getAmountAsInt(tank));
        }

        @Override
        public int getTankCapacity(int tank) {
            return (int) Math.min(Integer.MAX_VALUE, h.getCapacityAsLong(tank, h.getResource(tank)));
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return h.isValid(tank, FluidResource.of(stack));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            try (Transaction tx = Transaction.openRoot()) {
                int n = h.insert(FluidResource.of(resource), resource.getAmount(), tx);
                if (action.execute()) tx.commit();
                return n;
            }
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            FluidResource r = FluidResource.of(resource);
            try (Transaction tx = Transaction.openRoot()) {
                int n = h.extract(r, resource.getAmount(), tx);
                if (action.execute()) tx.commit();
                return r.toStack(n);
            }
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            for (int i = 0; i < h.size(); i++) {
                FluidResource r = h.getResource(i);
                if (r.isEmpty() || h.getAmountAsLong(i) <= 0) continue;
                try (Transaction tx = Transaction.openRoot()) {
                    int n = h.extract(i, r, maxDrain, tx);
                    if (n <= 0) continue;
                    if (action.execute()) tx.commit();
                    return r.toStack(n);
                }
            }
            return FluidStack.EMPTY;
        }
    }

    /** An EA handler as a capability; from* hands the EA handler back instead of wrapping it again. */
    private static final class ToItem implements IItemHandler {
        final ResourceHandler<ItemResource> h;

        ToItem(ResourceHandler<ItemResource> h) {
            this.h = h;
        }

        @Override
        public int getSlots() {
            return h.size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return h.getResource(slot).toStack(h.getAmountAsInt(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            try (Transaction tx = Transaction.openRoot()) {
                int n = h.insert(slot, ItemResource.of(stack), stack.getCount(), tx);
                if (!simulate) tx.commit();
                return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
            }
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemResource r = h.getResource(slot);
            if (r.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            try (Transaction tx = Transaction.openRoot()) {
                int n = h.extract(slot, r, Math.min(amount, r.getMaxStackSize()), tx);
                if (!simulate) tx.commit();
                return r.toStack(n);
            }
        }

        @Override
        public int getSlotLimit(int slot) {
            return (int) Math.min(Integer.MAX_VALUE, h.getCapacityAsLong(slot, h.getResource(slot)));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return h.isValid(slot, ItemResource.of(stack));
        }
    }

    /** An EA handler as a capability; from* hands the EA handler back instead of wrapping it again. */
    private static final class ToEnergy implements IEnergyStorage {
        final EnergyHandler h;

        ToEnergy(EnergyHandler h) {
            this.h = h;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            try (Transaction tx = Transaction.openRoot()) {
                int n = h.insert(maxReceive, tx);
                if (!simulate) tx.commit();
                return n;
            }
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            try (Transaction tx = Transaction.openRoot()) {
                int n = h.extract(maxExtract, tx);
                if (!simulate) tx.commit();
                return n;
            }
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, h.getAmountAsLong());
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, h.getCapacityAsLong());
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
