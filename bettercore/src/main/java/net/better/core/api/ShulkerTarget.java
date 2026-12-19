package net.better.core.api;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.entity.player.Player;

/** A shulker box carried in the player inventory, bound through its anvil name. */
public final class ShulkerTarget implements ContainerTarget {
    public static final int SLOTS = 27;

    private final Player player;
    private final int slot;
    private final String groupKey;
    private List<ItemStack> contents;
    private int moved;
    private boolean dirty;

    public ShulkerTarget(Player player, int slot, String groupKey) {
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
        return "潜影盒(槽位" + (slot + 1) + ")";
    }

    @Override
    public boolean valid() {
        var stack = player.getInventory().getItem(slot);
        return !stack.isEmpty() && BindingResolver.isShulkerBox(stack);
    }

    private void load() {
        if (contents != null) {
            return;
        }
        contents = new ArrayList<>(SLOTS);
        NonNullList<ItemStack> slots = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemStack box = player.getInventory().getItem(slot);
        ItemContainerContents existing = box.get(DataComponents.CONTAINER);
        if (existing != null) {
            existing.copyInto(slots);
        }
        for (ItemStack stack : slots) {
            contents.add(stack);
        }
    }

    @Override
    public int insert(ItemStack stack) {
        load();
        int amount = ItemMover.insertIntoSlots(contents, stack);
        if (amount > 0) {
            moved += amount;
            dirty = true;
        }
        return amount;
    }

    @Override
    public void flush() {
        if (!dirty || contents == null) {
            return;
        }
        ItemStack box = player.getInventory().getItem(slot);
        if (box.isEmpty()) {
            return;
        }
        NonNullList<ItemStack> slots = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < SLOTS && i < contents.size(); i++) {
            ItemStack stack = contents.get(i);
            if (!stack.isEmpty()) {
                slots.set(i, stack.copy());
            }
        }
        ItemStack updated = box.copy();
        updated.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        player.getInventory().setItem(slot, updated);
        player.getInventory().setChanged();
        dirty = false;
        contents = null;
    }
}
