package net.better.core.api;

import net.minecraft.world.item.ItemStack;

/** A single container that is bound to one group name. */
public interface ContainerTarget {
    /** Normalized group key this container is bound to. */
    String groupKey();

    /** Human readable location, used in chat messages. */
    String label();

    /** Moves as much of the stack as possible into this container. */
    int insert(ItemStack stack);

    /** Persists pending changes (shulker component write back, container dirty flag). */
    void flush();

    /** Whether the underlying container still exists. */
    boolean valid();
}
