package net.better.core.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.better.core.BetterCore;
import net.neoforged.fml.loading.FMLPaths;

/** Persists the group list as plain JSON next to the other configs. */
public final class GroupStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Group>>() {
    }.getType();
    private static boolean dirty = false;

    private GroupStore() {
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(BetterCore.MODID).resolve("groups.json");
    }

    public static List<Group> groups() {
        return GroupRegistry.all();
    }

    public static void load() {
        Path path = file();
        List<Group> loaded = new ArrayList<>();
        if (Files.exists(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                List<Group> parsed = GSON.fromJson(json, LIST_TYPE);
                if (parsed != null) {
                    loaded = parsed;
                }
            } catch (IOException | RuntimeException e) {
                BetterCore.LOG.warn("BetterCore groups.json unreadable, restoring defaults", e);
            }
        }
        if (loaded.isEmpty()) {
            loaded = DefaultGroups.create();
            dirty = true;
        }
        for (Group group : loaded) {
            if (group.id == null || group.id.isBlank()) {
                group.id = "group_" + Integer.toHexString(group.name.hashCode());
            }
            if (group.items == null) {
                group.items = new ArrayList<>();
            }
            if (group.tags == null) {
                group.tags = new ArrayList<>();
            }
            if (group.rule == null) {
                group.rule = "NONE";
            }
        }
        GroupRegistry.replaceAll(loaded);
        if (dirty) {
            save();
        }
    }

    public static void save() {
        Path path = file();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(GroupRegistry.all(), LIST_TYPE), StandardCharsets.UTF_8);
            dirty = false;
        } catch (IOException e) {
            BetterCore.LOG.warn("BetterCore could not save groups to {}", path, e);
        }
    }

    public static void markDirty() {
        dirty = true;
    }

    public static void saveIfDirty() {
        if (dirty) {
            save();
        }
    }
}
