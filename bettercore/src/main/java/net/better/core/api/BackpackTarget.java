package net.better.core.api;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Sophisticated Backpack carried in the player inventory. */
public final class BackpackTarget implements ContainerTarget {
    private final Player player;
    private final int slot;
    private final String groupKey;
    private Object wrapper;
    private Object handler;
    private int moved;

    public BackpackTarget(Player player, int slot, String groupKey) {
        this.player = player;
        this.slot = slot;
        this.groupKey = groupKey;
    }

    @Override
    public String groupKey() {
        return groupKey;
    }

    @Override
    public String label() {
        return "精妙背包(槽位" + (slot + 1) + ")";
    }

    @Override
    public boolean valid() {
        return !player.getInventory().getItem(slot).isEmpty() && BackpackCompat.available();
    }

    @Override
    public int insert(ItemStack stack) {
        if (handler == null) {
            ItemStack backpack = player.getInventory().getItem(slot);
            if (backpack.isEmpty()) {
                return 0;
            }
            wrapper = BackpackCompat.open(backpack);
            handler = BackpackCompat.handler(wrapper);
        }
        if (handler == null) {
            return 0;
        }
        int count = BackpackCompat.slotCount(handler);
        int total = 0;
        for (int i = 0; i < count && !stack.isEmpty(); i++) {
            ItemStack existing = BackpackCompat.getStack(handler, i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }
            int space = existing.getMaxStackSize() - existing.getCount();
            if (space <= 0) {
                continue;
            }
            int amount = Math.min(space, stack.getCount());
            ItemStack merged = existing.copy();
            merged.setCount(existing.getCount() + amount);
            BackpackCompat.setStack(handler, i, merged);
            stack.shrink(amount);
            total += amount;
        }
        for (int i = 0; i < count && !stack.isEmpty(); i++) {
            if (!BackpackCompat.getStack(handler, i).isEmpty()) {
                continue;
            }
            int amount = Math.min(stack.getMaxStackSize(), stack.getCount());
            ItemStack copy = stack.copy();
            copy.setCount(amount);
            BackpackCompat.setStack(handler, i, copy);
            stack.shrink(amount);
            total += amount;
        }
        moved += total;
        return total;
    }

    @Override
    public void flush() {
        if (moved > 0) {
            BackpackCompat.markChanged(wrapper);
            moved = 0;
        }
    }
}
