package net.better.core.api;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** The player's ender chest, bound through a sign next to an ender chest block. */
public final class EnderTarget implements ContainerTarget {
    private final Container container;
    private final String groupKey;

    public EnderTarget(Container container, String groupKey) {
        this.container = container;
        this.groupKey = groupKey;
    }

    @Override
    public String groupKey() {
        return groupKey;
    }

    @Override
    public String label() {
        return "末影箱";
    }

    @Override
    public boolean valid() {
        return container != null;
    }

    @Override
    public int insert(ItemStack stack) {
        return container == null ? 0 : ItemMover.insertIntoContainer(container, stack);
    }

    @Override
    public void flush() {
        if (container != null) {
            container.setChanged();
        }
    }
}
