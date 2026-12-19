package net.better.core.modules.path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.better.core.bootstrap.PathBootstrap;
import net.neoforged.fml.loading.FMLPaths;

/** Tiny JSON config for BetterPath. No third party config library on purpose. */
public final class PathConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static PathConfig instance = new PathConfig();

    public int version = 1;
    /** Horizontal scan radius in blocks around the player. */
    public int radius = 8;
    /** Vertical scan range: -vertical .. +vertical. */
    public int vertical = 2;
    /** Also print nodes whose malus is 0 (the walkable baseline). Off keeps the screen readable. */
    public boolean showZero = false;
    /** Draw the red ideal route from the block you are looking at to your feet. */
    public boolean showRoute = true;
    /** Start with the overlay enabled. */
    public boolean enabled = false;
    public boolean notifyChat = true;
    public boolean announceHotkeys = true;

    public List<String> toggleCandidates = new ArrayList<>(Arrays.asList(
            "CTRL_SHIFT_G", "CTRL_SHIFT_U", "CTRL_SHIFT_H", "CTRL_SHIFT_N", "CTRL_SHIFT_M"));
    public List<String> cycleCandidates = new ArrayList<>(Arrays.asList(
            "CTRL_SHIFT_V", "CTRL_SHIFT_Y", "CTRL_SHIFT_I", "CTRL_SHIFT_L", "CTRL_SHIFT_T"));
    public List<String> routeCandidates = new ArrayList<>(Arrays.asList(
            "CTRL_SHIFT_B", "CTRL_SHIFT_Z", "CTRL_SHIFT_C", "CTRL_SHIFT_F", "CTRL_SHIFT_X"));
    public String claimedToggle = "";
    public String claimedCycle = "";
    public String claimedRoute = "";

    public static PathConfig get() {
        return instance;
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(PathBootstrap.MODID).resolve("config.json");
    }

    public static void load() {
        Path path = file();
        try {
            if (Files.exists(path)) {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                PathConfig parsed = GSON.fromJson(json, PathConfig.class);
                if (parsed != null) {
                    instance = parsed;
                }
            } else {
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
            }
            instance.repair();
        } catch (IOException | JsonSyntaxException e) {
            PathBootstrap.LOG.warn("BetterPath config unreadable, using defaults", e);
        }
    }

    private void repair() {
        if (toggleCandidates == null || toggleCandidates.isEmpty()) {
            toggleCandidates = new ArrayList<>(List.of("CTRL_SHIFT_G", "CTRL_SHIFT_U", "CTRL_SHIFT_H", "CTRL_SHIFT_N", "CTRL_SHIFT_M"));
        }
        if (cycleCandidates == null || cycleCandidates.isEmpty()) {
            cycleCandidates = new ArrayList<>(List.of("CTRL_SHIFT_V", "CTRL_SHIFT_Y", "CTRL_SHIFT_I", "CTRL_SHIFT_L", "CTRL_SHIFT_T"));
        }
        if (routeCandidates == null || routeCandidates.isEmpty()) {
            routeCandidates = new ArrayList<>(List.of("CTRL_SHIFT_B", "CTRL_SHIFT_Z", "CTRL_SHIFT_C", "CTRL_SHIFT_F", "CTRL_SHIFT_X"));
        }
        radius = Math.max(3, Math.min(24, radius));
        vertical = Math.max(0, Math.min(6, vertical));
    }

    public static void save() {
        Path path = file();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            PathBootstrap.LOG.warn("BetterPath could not save config to {}", path, e);
        }
    }
}
