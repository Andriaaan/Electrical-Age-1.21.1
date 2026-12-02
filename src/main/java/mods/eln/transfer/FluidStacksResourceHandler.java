package mods.eln.transfer;

import net.minecraft.core.NonNullList;
import net.neoforged.neoforge.fluids.FluidStack;

/** Fluid tanks of one capacity, transactional; {@link #onContentsChanged} after the outermost commit. */
public class FluidStacksResourceHandler extends SnapshotJournal<FluidStack[]> implements ResourceHandler<FluidResource> {
    protected final NonNullList<FluidStack> stacks;
    protected final int capacity;

    public FluidStacksResourceHandler(int size, int capacity) {
        this.stacks = NonNullList.withSize(size, FluidStack.EMPTY);
        this.capacity = capacity;
    }

    @Override
    public int size() {
        return stacks.size();
    }

    @Override
    public FluidResource getResource(int index) {
        return FluidResource.of(stacks.get(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return stacks.get(index).getAmount();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return getCapacity(index, resource);
    }

    protected int getCapacity(int index, FluidResource resource) {
        return capacity;
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return true;
    }

    /** Set an index's contents directly, outside any transaction (loading, device code). */
    public void set(int index, FluidResource resource, int amount) {
        stacks.set(index, resource.toStack(amount));
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
        if (resource.isEmpty() || amount <= 0 || index < 0 || index >= size() || !isValid(index, resource)) return 0;
        FluidStack in = stacks.get(index);
        if (!in.isEmpty() && !resource.matches(in)) return 0;
        int room = getCapacity(index, resource) - in.getAmount();
        int n = Math.min(amount, room);
        if (n <= 0) return 0;
        updateSnapshots(tx);
        stacks.set(index, resource.toStack(in.getAmount() + n));
        return n;
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
        if (resource.isEmpty() || amount <= 0 || index < 0 || index >= size()) return 0;
        FluidStack in = stacks.get(index);
        if (in.isEmpty() || !resource.matches(in)) return 0;
        int n = Math.min(amount, in.getAmount());
        updateSnapshots(tx);
        stacks.set(index, in.getAmount() - n <= 0 ? FluidStack.EMPTY : in.copyWithAmount(in.getAmount() - n));
        return n;
    }

    protected void onContentsChanged(int index, FluidStack previousContents) {
    }

    @Override
    protected FluidStack[] createSnapshot() {
        FluidStack[] s = new FluidStack[stacks.size()];
        for (int i = 0; i < s.length; i++) s[i] = stacks.get(i).copy();
        return s;
    }

    @Override
    protected void revertToSnapshot(FluidStack[] snapshot) {
        for (int i = 0; i < snapshot.length; i++) stacks.set(i, snapshot[i]);
    }

    @Override
    protected void onRootCommit(FluidStack[] original) {
        for (int i = 0; i < original.length; i++)
            if (!FluidStack.matches(original[i], stacks.get(i))) onContentsChanged(i, original[i]);
    }
}
