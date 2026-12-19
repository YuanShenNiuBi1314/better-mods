package net.better.core.api;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Small helpers shared by the classifier and the binding resolver. */
public final class ItemUtil {
    private static final Map<String, TagKey<Item>> TAG_CACHE = new ConcurrentHashMap<>();

    private ItemUtil() {
    }

    public static ResourceLocation idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    /** Registry path of the item, e.g. "iron_ore" for minecraft:iron_ore. */
    public static String path(ItemStack stack) {
        ResourceLocation id = idOf(stack.getItem());
        return id == null ? "" : id.getPath();
    }

    public static String idString(ItemStack stack) {
        ResourceLocation id = idOf(stack.getItem());
        return id == null ? "" : id.toString();
    }

    /** Case and formatting insensitive key used to match anvil / sign names. */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String stripped = stripFormatting(text);
        return stripped.replace('\u00A0', ' ').trim().toLowerCase(Locale.ROOT);
    }

    public static String stripFormatting(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00A7' && i + 1 < text.length()) {
                i++;
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /** First line of the display name, formatting removed. */
    public static String firstLine(Component component) {
        String full = stripFormatting(component.getString());
        int nl = full.indexOf('\n');
        return (nl >= 0 ? full.substring(0, nl) : full).trim();
    }

    public static TagKey<Item> itemTag(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        return TAG_CACHE.computeIfAbsent(name, key -> {
            try {
                ResourceLocation id = key.indexOf(':') >= 0 ? ResourceLocation.parse(key) : ResourceLocation.withDefaultNamespace(key);
                return TagKey.create(Registries.ITEM, id);
            } catch (RuntimeException e) {
                return null;
            }
        });
    }

    public static boolean hasTag(ItemStack stack, String tag) {
        TagKey<Item> key = itemTag(tag);
        return key != null && stack.is(key);
    }
}
