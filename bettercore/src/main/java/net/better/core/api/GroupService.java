package net.better.core.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Mutations the config screen is allowed to perform, plus the JSON used to sync them. */
public final class GroupService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Group>>() {
    }.getType();

    private GroupService() {
    }

    public static synchronized Group create(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty() || GroupRegistry.byName(trimmed).isPresent() || GroupRegistry.byId(trimmed).isPresent()) {
            return null;
        }
        Group group = new Group(GroupRegistry.uniqueId(trimmed), trimmed, "minecraft:chest", 0xE8C55A, "NONE", false);
        group.items = new ArrayList<>();
        group.tags = new ArrayList<>();
        GroupRegistry.add(group);
        persist();
        return group;
    }

    public static synchronized Optional<Group> find(String reference) {
        if (reference == null || reference.isBlank()) {
            return Optional.empty();
        }
        Optional<Group> byId = GroupRegistry.byId(reference.trim());
        if (byId.isPresent()) {
            return byId;
        }
        return GroupRegistry.byName(reference);
    }

    public static synchronized boolean delete(String reference) {
        Optional<Group> found = find(reference);
        if (found.isEmpty()) {
            return false;
        }
        GroupRegistry.remove(found.get());
        persist();
        return true;
    }

    public static synchronized boolean addItem(String reference, String rawId) {
        Optional<Group> found = find(reference);
        if (found.isEmpty()) {
            return false;
        }
        String id = normalizeId(rawId);
        if (id.isEmpty() || found.get().items.contains(id)) {
            return false;
        }
        found.get().items.add(id);
        persist();
        return true;
    }

    public static synchronized boolean removeItem(String reference, String rawId) {
        Optional<Group> found = find(reference);
        if (found.isEmpty()) {
            return false;
        }
        boolean removed = found.get().items.remove(normalizeId(rawId));
        if (removed) {
            persist();
        }
        return removed;
    }

    public static synchronized boolean addTag(String reference, String tag) {
        Optional<Group> found = find(reference);
        if (found.isEmpty() || tag == null || tag.isBlank()) {
            return false;
        }
        String value = tag.trim();
        if (!found.get().tags.contains(value)) {
            found.get().tags.add(value);
            persist();
            return true;
        }
        return false;
    }

    public static String normalizeId(String raw) {
        if (raw == null) {
            return "";
        }
        String id = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (id.isEmpty()) {
            return "";
        }
        if (!id.contains(":")) {
            id = "minecraft:" + id;
        }
        return id;
    }

    public static String toJson() {
        return GSON.toJson(GroupRegistry.all(), LIST_TYPE);
    }

    public static List<Group> parse(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<Group> parsed = GSON.fromJson(json, LIST_TYPE);
            if (parsed == null) {
                return new ArrayList<>();
            }
            for (Group group : parsed) {
                if (group.items == null) {
                    group.items = new ArrayList<>();
                }
                if (group.tags == null) {
                    group.tags = new ArrayList<>();
                }
            }
            return parsed;
        } catch (RuntimeException e) {
            net.better.core.BetterCore.LOG.warn("BetterCore could not parse synced groups", e);
            return new ArrayList<>();
        }
    }

    public static synchronized void persist() {
        GroupStore.markDirty();
        GroupStore.saveIfDirty();
    }
}
