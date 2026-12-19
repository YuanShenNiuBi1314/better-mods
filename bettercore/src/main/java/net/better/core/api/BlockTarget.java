package net.better.core.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** A world container (chest, copper chest, barrel) bound through an adjacent plain sign. */
public final class BlockTarget implements ContainerTarget {
    private final Container container;
    private final BlockPos pos;
    private final String groupKey;

    public BlockTarget(Container container, BlockPos pos, String groupKey) {
        this.container = container;
        this.pos = pos;
        this.groupKey = groupKey;
    }

    @Override
    public String groupKey() {
        return groupKey;
    }

    @Override
    public String label() {
        return "容器" + pos.toShortString();
    }

    @Override
    public boolean valid() {
        return !container.isEmpty() || container.getContainerSize() > 0;
    }

    @Override
    public int insert(ItemStack stack) {
        return ItemMover.insertIntoContainer(container, stack);
    }

    @Override
    public void flush() {
        container.setChanged();
    }
}
