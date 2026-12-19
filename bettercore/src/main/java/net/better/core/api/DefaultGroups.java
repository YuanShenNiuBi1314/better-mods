package net.better.core.api;

import java.util.ArrayList;
import java.util.List;

/** The shipped starter set. Every entry stays editable in the config screen. */
public final class DefaultGroups {
    private DefaultGroups() {
    }

    public static List<Group> create() {
        List<Group> groups = new ArrayList<>();
        groups.add(rule("ores", "矿石", "minecraft:iron_ore", 0xC9C9C9, "ORE"));
        groups.add(rule("tools", "工具及盔甲", "minecraft:iron_pickaxe", 0xB58B5C, "TOOL_ARMOR"));
        groups.add(rule("books", "附魔书", "minecraft:enchanted_book", 0xD08FE8, "ENCHANTED_BOOK"));
        groups.add(rule("crops", "农产品", "minecraft:wheat", 0xE8C55A, "CROP"));
        groups.add(rule("decor", "装饰品", "minecraft:flower_pot", 0x6FD3C7, "DECOR"));
        groups.add(rule("redstone", "红石", "minecraft:redstone", 0xE04B4B, "REDSTONE"));
        groups.add(rule("potions", "药水", "minecraft:potion", 0x9C6BE0, "POTION"));
        groups.add(rule("blocks", "建筑方块", "minecraft:stone_bricks", 0x9A9A9A, "BLOCK"));
        return groups;
    }

    private static Group rule(String id, String name, String icon, int color, String rule) {
        return new Group(id, name, icon, color, rule, true);
    }
}
