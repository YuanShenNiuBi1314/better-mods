package net.better.core.api;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Decides which inventory slots survive a "tools and armour" transfer.
 *
 * <p>Armour that is actually worn never sits in the 36 inventory slots, so it is safe by
 * construction. What this class protects is the rest: the stack in the selected hotbar
 * slot, and one best specimen per tool kind, so a player pressing the transfer combo by
 * accident does not end up weaponless with their only pickaxe inside a shulker box.</p>
 */
public final class ToolKeeper {
    private static final String[] KINDS = {
            "_sword", "_pickaxe", "_axe", "_shovel", "_hoe", "_crossbow", "_bow", "_trident",
            "_fishing_rod", "_shield"
    };

    private static final String[] TIERS = {
            "netherite", "diamond", "iron", "gold", "stone", "wood"
    };

    private ToolKeeper() {
    }

    /** Slot indices that must not be moved, given how many slots the transfer scans. */
    public static Set<Integer> keepSlots(Inventory inventory, int slots) {
        Set<Integer> keep = new HashSet<>();
        BetterConfig config = BetterConfig.get();
        if (config.keepSelectedSlot) {
            int selected = inventory.getSelectedSlot();
            if (selected >= 0 && selected < slots) {
                keep.add(selected);
            }
        }
        if (!config.keepBestTools) {
            return keep;
        }
        Map<String, Integer> bestSlot = new HashMap<>();
        Map<String, Integer> bestScore = new HashMap<>();
        for (int i = 0; i < slots; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            String kind = kindOf(stack);
            if (kind == null) {
                continue;
            }
            int score = score(stack);
            Integer previous = bestScore.get(kind);
            if (previous == null || score > previous) {
                bestScore.put(kind, score);
                bestSlot.put(kind, i);
            }
        }
        keep.addAll(bestSlot.values());
        return keep;
    }

    /** "minecraft:diamond_pickaxe" -> "_pickaxe", or null when the stack is not a tool. */
    public static String kindOf(ItemStack stack) {
        String id = ItemUtil.idString(stack);
        if (id == null) {
            return null;
        }
        for (String kind : KINDS) {
            if (id.endsWith(kind)) {
                return kind;
            }
        }
        return null;
    }

    /** Enchantment levels dominate, then material tier, then remaining durability. */
    public static int score(ItemStack stack) {
        int enchantments = 0;
        ItemEnchantments stored = stack.get(DataComponents.ENCHANTMENTS);
        if (stored != null) {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : stored.entrySet()) {
                enchantments += entry.getIntValue();
            }
        }
        int durability = stack.isDamageableItem()
                ? (int) (100L * (stack.getMaxDamage() - stack.getDamageValue()) / Math.max(1, stack.getMaxDamage()))
                : 50;
        return enchantments * 1000 + tierOf(stack) * 50 + durability;
    }

    private static int tierOf(ItemStack stack) {
        String id = ItemUtil.idString(stack);
        if (id != null) {
            for (int i = 0; i < TIERS.length; i++) {
                if (id.contains(TIERS[i])) {
                    return TIERS.length - i;
                }
            }
        }
        return 3;
    }
}
