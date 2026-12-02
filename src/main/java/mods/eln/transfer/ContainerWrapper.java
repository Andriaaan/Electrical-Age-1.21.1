package mods.eln.transfer;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;

/**
 * A vanilla Container as a transactional item handler: the slots are journaled, setChanged() after the outermost
 * commit. With a side, a WorldlyContainer's sided rules (slots for the face, canPlaceItemThroughFace,
 * canTakeItemThroughFace).
 */
public class ContainerWrapper extends SnapshotJournal<ItemStack[]> implements ResourceHandler<ItemResource> {
    protected final Container container;
    private final int[] slots;
    private final WorldlyContainer worldly;
    private final Direction side;

    public ContainerWrapper(Container container) {
        this.container = container;
        this.slots = null;
        this.worldly = null;
        this.side = null;
    }

    public ContainerWrapper(WorldlyContainer container, Direction side) {
        this.container = container;
        this.slots = container.getSlotsForFace(side);
        this.worldly = container;
        this.side = side;
    }

    private int slot(int index) {
        return slots == null ? index : slots[index];
    }

    @Override
    public int size() {
        return slots == null ? container.getContainerSize() : slots.length;
    }

    @Override
    public ItemResource getResource(int index) {
        return ItemResource.of(container.getItem(slot(index)));
    }

    @Override
    public long getAmountAsLong(int index) {
        return container.getItem(slot(index)).getCount();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        int max = container.getMaxStackSize();
        return resource.isEmpty() ? max : Math.min(max, resource.getMaxStackSize());
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        int s = slot(index);
        ItemStack st = resource.toStack(1);
        if (!container.canPlaceItem(s, st)) return false;
        return worldly == null || worldly.canPlaceItemThroughFace(s, st, side);
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext tx) {
        if (resource.isEmpty() || amount <= 0 || index < 0 || index >= size() || !isValid(index, resource)) return 0;
        int s = slot(index);
        ItemStack in = container.getItem(s);
        if (!in.isEmpty() && !resource.matches(in)) return 0;
        int n = (int) Math.min(amount, getCapacityAsLong(index, resource) - in.getCount());
        if (n <= 0) return 0;
        updateSnapshots(tx);
        container.setItem(s, resource.toStack(in.getCount() + n));
        return n;
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext tx) {
        if (resource.isEmpty() || amount <= 0 || index < 0 || index >= size()) return 0;
        int s = slot(index);
        ItemStack in = container.getItem(s);
        if (in.isEmpty() || !resource.matches(in)) return 0;
        if (worldly != null && !worldly.canTakeItemThroughFace(s, in, side)) return 0;
        int n = Math.min(amount, in.getCount());
        updateSnapshots(tx);
        container.setItem(s, in.getCount() - n <= 0 ? ItemStack.EMPTY : in.copyWithCount(in.getCount() - n));
        return n;
    }

    @Override
    protected ItemStack[] createSnapshot() {
        ItemStack[] a = new ItemStack[container.getContainerSize()];
        for (int i = 0; i < a.length; i++) a[i] = container.getItem(i).copy();
        return a;
    }

    @Override
    protected void revertToSnapshot(ItemStack[] snapshot) {
        for (int i = 0; i < snapshot.length; i++) container.setItem(i, snapshot[i]);
    }

    @Override
    protected void onRootCommit(ItemStack[] original) {
        container.setChanged();
    }
}
