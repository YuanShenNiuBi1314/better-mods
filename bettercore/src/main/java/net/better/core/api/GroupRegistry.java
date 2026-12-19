package net.better.core.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

/** Ordered group list. First match wins, so built-in groups stay ahead of custom ones. */
public final class GroupRegistry {
    private static final List<Group> GROUPS = new ArrayList<>();

    private GroupRegistry() {
    }

    public static synchronized List<Group> all() {
        return GROUPS;
    }

    public static synchronized Map<String, Group> byKey() {
        Map<String, Group> map = new LinkedHashMap<>();
        for (Group group : GROUPS) {
            map.put(group.key(), group);
        }
        return map;
    }

    public static synchronized Optional<Group> byName(String displayName) {
        String key = ItemUtil.normalize(displayName);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        for (Group group : GROUPS) {
            if (group.key().equals(key)) {
                return Optional.of(group);
            }
        }
        return Optional.empty();
    }

    public static synchronized Optional<Group> byId(String id) {
        for (Group group : GROUPS) {
            if (group.id.equalsIgnoreCase(id)) {
                return Optional.of(group);
            }
        }
        return Optional.empty();
    }

    public static synchronized Group match(ItemStack stack) {
        for (Group group : GROUPS) {
            if (group.matches(stack)) {
                return group;
            }
        }
        return null;
    }

    public static synchronized void replaceAll(List<Group> groups) {
        GROUPS.clear();
        for (Group group : groups) {
            GROUPS.add(group);
        }
    }

    public static synchronized void add(Group group) {
        GROUPS.add(group);
    }

    public static synchronized boolean remove(Group group) {
        return GROUPS.remove(group);
    }

    public static synchronized String uniqueId(String base) {
        String candidate = base.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        if (candidate.replace("_", "").isBlank()) {
            candidate = "group";
        }
        String id = candidate;
        int i = 1;
        while (byId(id).isPresent()) {
            id = candidate + "_" + (++i);
        }
        return id;
    }
}
