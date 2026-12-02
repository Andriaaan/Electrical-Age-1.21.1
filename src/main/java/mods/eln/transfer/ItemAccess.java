package mods.eln.transfer;

import net.minecraft.world.item.ItemStack;

/** One stack seen as a resource and a count; {@link #exchange} replaces it, journaled. */
public final class ItemAccess extends SnapshotJournal<ItemStack> {
    private final ItemStack stack;

    private ItemAccess(ItemStack stack) {
        this.stack = stack;
    }

    /** Access to the stack itself: exchanges change it in place. */
    public static ItemAccess forStack(ItemStack stack) {
        return new ItemAccess(stack);
    }

    public ItemResource getResource() {
        return ItemResource.of(stack);
    }

    public int getAmount() {
        return stack.getCount();
    }

    /** Replace count items of the stack by the given resource; returns how many were exchanged (all or none). */
    public int exchange(ItemResource resource, int count, TransactionContext tx) {
        if (count <= 0 || count > stack.getCount() || resource.isEmpty()) return 0;
        if (count != stack.getCount() && !resource.matches(stack)) return 0;
        updateSnapshots(tx);
        apply(resource.toStack(count));
        return count;
    }

    private void apply(ItemStack from) {
        if (from.getItem() != stack.getItem()) throw new IllegalStateException("ItemAccess cannot change the item kind");
        copyComponents(from, stack);
    }

    /** Make to's components those of from (removing the ones from lacks). */
    static void copyComponents(ItemStack from, ItemStack to) {
        net.minecraft.core.component.DataComponentPatch.Builder b = net.minecraft.core.component.DataComponentPatch.builder();
        for (net.minecraft.core.component.TypedDataComponent<?> c : to.getComponents())
            if (!from.has(c.type())) b.remove(c.type());
        to.applyComponents(b.build());
        to.applyComponents(from.getComponents());
    }

    @Override
    protected ItemStack createSnapshot() {
        return stack.copy();
    }

    @Override
    protected void revertToSnapshot(ItemStack snapshot) {
        copyComponents(snapshot, stack);
    }
}
