package net.better.core.api;

import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Built-in rules behind the default groups. Rules are intentionally tag first and
 * name second so they keep working when a mod adds new ores or tools, and a group
 * can always be edited by hand in the config screen.
 */
public final class ItemClassifier {
    private static final Set<String> CROP_ITEMS = Set.of(
            "minecraft:wheat", "minecraft:wheat_seeds", "minecraft:carrot", "minecraft:potato",
            "minecraft:beetroot", "minecraft:beetroot_seeds", "minecraft:sugar_cane",
            "minecraft:bamboo", "minecraft:cocoa_beans", "minecraft:melon", "minecraft:melon_slice",
            "minecraft:melon_seeds", "minecraft:pumpkin", "minecraft:pumpkin_seeds", "minecraft:egg",
            "minecraft:honeycomb", "minecraft:honey_bottle", "minecraft:sweet_berries",
            "minecraft:glow_berries", "minecraft:kelp", "minecraft:torchflower_seeds",
            "minecraft:pitcher_pod", "minecraft:nether_wart", "minecraft:chorus_fruit",
            "minecraft:apple", "minecraft:red_mushroom", "minecraft:brown_mushroom");

    private static final Set<String> REDSTONE_ITEMS = Set.of(
            "minecraft:redstone", "minecraft:redstone_block", "minecraft:redstone_torch",
            "minecraft:repeater", "minecraft:comparator", "minecraft:piston", "minecraft:sticky_piston",
            "minecraft:observer", "minecraft:dispenser", "minecraft:dropper", "minecraft:hopper",
            "minecraft:note_block", "minecraft:target", "minecraft:lever", "minecraft:tripwire_hook",
            "minecraft:daylight_detector", "minecraft:sculk_sensor", "minecraft:calibrated_sculk_sensor",
            "minecraft:redstone_lamp", "minecraft:crafter", "minecraft:copper_bulb");

    private static final String[] ORE_SUFFIXES = {"_ore", "_ingot", "_nugget", "_dust", "_gem", "_shard"};
    private static final String[] TOOL_SUFFIXES = {
            "_sword", "_pickaxe", "_axe", "_shovel", "_hoe", "_helmet", "_chestplate",
            "_leggings", "_boots", "_spear", "_mace"};
    private static final String[] DECOR_WORDS = {
            "flower", "leaves", "sapling", "candle", "banner", "painting", "item_frame",
            "lantern", "lamp", "torch", "flower_pot", "carpet", "glass_pane", "sign",
            "head", "skull", "pot", "chain", "fence", "bricks"};

    private ItemClassifier() {
    }

    public static boolean matches(String rule, ItemStack stack) {
        if (rule == null || stack.isEmpty()) {
            return false;
        }
        return switch (rule) {
            case "ORE" -> isOre(stack);
            case "TOOL_ARMOR" -> isToolOrArmor(stack);
            case "ENCHANTED_BOOK" -> stack.getItem() == Items.ENCHANTED_BOOK;
            case "CROP" -> isCrop(stack);
            case "DECOR" -> isDecor(stack);
            case "REDSTONE" -> isRedstone(stack);
            case "POTION" -> stack.has(DataComponents.POTION_CONTENTS);
            case "BLOCK" -> stack.getItem() instanceof BlockItem;
            default -> false;
        };
    }

    private static boolean isOre(ItemStack stack) {
        String path = ItemUtil.path(stack);
        if (path.startsWith("raw_")) {
            return true;
        }
        for (String suffix : ORE_SUFFIXES) {
            if (path.endsWith(suffix)) {
                return true;
            }
        }
        return ItemUtil.hasTag(stack, "c:ores") || ItemUtil.hasTag(stack, "c:raw_materials")
                || ItemUtil.hasTag(stack, "c:ingots") || ItemUtil.hasTag(stack, "c:nuggets")
                || ItemUtil.hasTag(stack, "c:gems") || ItemUtil.hasTag(stack, "c:dusts")
                || ItemUtil.hasTag(stack, "minecraft:coals");
    }

    private static boolean isToolOrArmor(ItemStack stack) {
        if (stack.has(DataComponents.TOOL) || stack.getItem() instanceof ArmorItem
                || stack.getItem() == Items.SHIELD) {
            return true;
        }
        String path = ItemUtil.path(stack);
        for (String suffix : TOOL_SUFFIXES) {
            if (path.endsWith(suffix)) {
                return true;
            }
        }
        return ItemUtil.hasTag(stack, "c:tools") || ItemUtil.hasTag(stack, "c:armors");
    }

    private static boolean isCrop(ItemStack stack) {
        String path = ItemUtil.path(stack);
        if (path.endsWith("_seeds") || path.endsWith("_pod")) {
            return true;
        }
        if (CROP_ITEMS.contains(ItemUtil.idString(stack))) {
            return true;
        }
        if (ItemUtil.hasTag(stack, "c:crops") || ItemUtil.hasTag(stack, "c:seeds")) {
            return true;
        }
        return stack.has(DataComponents.FOOD) && !(stack.getItem() instanceof ArmorItem);
    }

    private static boolean isDecor(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem)) {
            return false;
        }
        if (ItemUtil.hasTag(stack, "minecraft:flowers") || ItemUtil.hasTag(stack, "minecraft:leaves")
                || ItemUtil.hasTag(stack, "minecraft:saplings")) {
            return true;
        }
        String path = ItemUtil.path(stack);
        for (String word : DECOR_WORDS) {
            if (path.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isRedstone(ItemStack stack) {
        if (REDSTONE_ITEMS.contains(ItemUtil.idString(stack))) {
            return true;
        }
        String path = ItemUtil.path(stack);
        return path.equals("redstone") || path.endsWith("_button") || path.endsWith("_pressure_plate");
    }
}
