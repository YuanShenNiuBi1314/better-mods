package net.better.core.api;

import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Stack merging shared by every container flavour. */
public final class ItemMover {
    private ItemMover() {
    }

    public static int insertIntoContainer(Container container, ItemStack source) {
        int moved = 0;
        int size = container.getContainerSize();
        for (int i = 0; i < size && !source.isEmpty(); i++) {
            ItemStack slot = container.getItem(i);
            if (slot.isEmpty() || !ItemStack.isSameItemSameComponents(slot, source)) {
                continue;
            }
            int limit = slot.getMaxStackSize();
            int space = limit - slot.getCount();
            if (space <= 0) {
                continue;
            }
            int amount = Math.min(space, source.getCount());
            slot.setCount(slot.getCount() + amount);
            container.setItem(i, slot);
            source.shrink(amount);
            moved += amount;
        }
        for (int i = 0; i < size && !source.isEmpty(); i++) {
            if (!container.getItem(i).isEmpty()) {
                continue;
            }
            int amount = Math.min(source.getMaxStackSize(), source.getCount());
            ItemStack copy = source.copy();
            copy.setCount(amount);
            container.setItem(i, copy);
            source.shrink(amount);
            moved += amount;
        }
        return moved;
    }

    public static int insertIntoSlots(List<ItemStack> slots, ItemStack source) {
        int moved = 0;
        for (int i = 0; i < slots.size() && !source.isEmpty(); i++) {
            ItemStack slot = slots.get(i);
            if (slot.isEmpty() || !ItemStack.isSameItemSameComponents(slot, source)) {
                continue;
            }
            int space = slot.getMaxStackSize() - slot.getCount();
            if (space <= 0) {
                continue;
            }
            int amount = Math.min(space, source.getCount());
            slot.setCount(slot.getCount() + amount);
            source.shrink(amount);
            moved += amount;
        }
        for (int i = 0; i < slots.size() && !source.isEmpty(); i++) {
            if (!slots.get(i).isEmpty()) {
                continue;
            }
            int amount = Math.min(source.getMaxStackSize(), source.getCount());
            ItemStack copy = source.copy();
            copy.setCount(amount);
            slots.set(i, copy);
            source.shrink(amount);
            moved += amount;
        }
        return moved;
    }
}
