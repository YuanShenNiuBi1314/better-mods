package net.better.core.api;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * One named bucket of items. The name is the binding key: an anvil renamed shulker box
 * or a sign renamed chest carrying exactly this name feeds this group.
 */
public final class Group {
    public String id = "custom";
    public String name = "新组别";
    public String icon = "minecraft:chest";
    public int color = 0xFFFFFF;
    /** Optional built-in rule (ORE, TOOL_ARMOR, ENCHANTED_BOOK, CROP, DECOR, REDSTONE, POTION, BLOCK). */
    public String rule = "NONE";
    /** Explicit item ids, always honoured in addition to the rule. */
    public List<String> items = new ArrayList<>();
    /** Item tags, e.g. "c:ores". */
    public List<String> tags = new ArrayList<>();
    public boolean builtin = false;

    public Group() {
    }

    public Group(String id, String name, String icon, int color, String rule, boolean builtin) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.color = color;
        this.rule = rule;
        this.builtin = builtin;
    }

    public String key() {
        return ItemUtil.normalize(name);
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        String idString = ItemUtil.idString(stack);
        if (items != null && items.contains(idString)) {
            return true;
        }
        if (tags != null) {
            for (String tag : tags) {
                if (ItemUtil.hasTag(stack, tag)) {
                    return true;
                }
            }
        }
        return ItemClassifier.matches(rule, stack);
    }

    public boolean matchesItemId(String id) {
        return items != null && items.contains(id);
    }

    public Group copy() {
        Group g = new Group(id, name, icon, color, rule, builtin);
        g.items = new ArrayList<>(items == null ? List.of() : items);
        g.tags = new ArrayList<>(tags == null ? List.of() : tags);
        return g;
    }
}
