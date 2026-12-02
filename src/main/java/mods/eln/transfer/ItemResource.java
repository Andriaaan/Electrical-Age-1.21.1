package mods.eln.transfer;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** An item with its components, without a count. */
public final class ItemResource implements Resource {
    public static final ItemResource EMPTY = new ItemResource(ItemStack.EMPTY);

    /** One of the item, never mutated. */
    private final ItemStack stack;

    private ItemResource(ItemStack stack) {
        this.stack = stack;
    }

    public static ItemResource of(ItemStack stack) {
        return stack.isEmpty() ? EMPTY : new ItemResource(stack.copyWithCount(1));
    }

    public static ItemResource of(ItemLike item) {
        ItemStack s = new ItemStack(item);
        return s.isEmpty() ? EMPTY : new ItemResource(s);
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    public Item getItem() {
        return stack.getItem();
    }

    public boolean is(Item item) {
        return stack.is(item);
    }

    public boolean matches(ItemStack other) {
        return isEmpty() ? other.isEmpty() : ItemStack.isSameItemSameComponents(stack, other);
    }

    public int getMaxStackSize() {
        return stack.getMaxStackSize();
    }

    public ItemStack toStack(int count) {
        return isEmpty() || count <= 0 ? ItemStack.EMPTY : stack.copyWithCount(count);
    }

    public ItemStack toStack() {
        return toStack(1);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemResource r && (r.isEmpty() ? isEmpty() : matches(r.stack));
    }

    @Override
    public int hashCode() {
        return isEmpty() ? 0 : ItemStack.hashItemAndComponents(stack);
    }

    @Override
    public String toString() {
        return isEmpty() ? "ItemResource[empty]" : "ItemResource[" + stack.getItem() + "]";
    }
}
