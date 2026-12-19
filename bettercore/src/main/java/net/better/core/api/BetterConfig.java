package net.better.core.api;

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
import net.better.core.BetterCore;
import net.neoforged.fml.loading.FMLPaths;

/** Tiny JSON config for the whole series. No third party config library is used on purpose. */
public final class BetterConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static BetterConfig instance = new BetterConfig();

    public int version = 1;
    public int scanRadius = 12;
    public boolean notifyChat = true;
    public boolean transferHotbar = true;
    public boolean debugLog = false;
    public boolean allowBarrels = true;
    /**
     * Ordered candidates for the config screen combo. The client claims the first
     * candidate that no other key mapping already occupies and reports the choice.
     */
    public List<String> configKeyCandidates = new ArrayList<>(Arrays.asList(
            "CTRL_SHIFT_R", "CTRL_SHIFT_O", "CTRL_SHIFT_P", "CTRL_SHIFT_K", "CTRL_SHIFT_J"));
        // Never offer Ctrl+Shift+E: E is bound to "open inventory" in vanilla, so the
        // inventory screen would swallow the press before our tick handler ever sees it.
    /** Combo that was actually claimed, persisted so it stays stable between launches. */
    public String claimedConfigKey = "";
    public boolean announceHotkeys = true;
    /** Keep the currently selected hotbar stack where it is during a transfer. */
    public boolean keepSelectedSlot = true;
    /** For the tool group keep the best tool of each kind (sword/pickaxe/axe/bow...) and move the rest. */
    public boolean keepBestTools = true;

    public static BetterConfig get() {
        return instance;
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(BetterCore.MODID).resolve("config.json");
    }

    public static void load() {
        Path path = file();
        try {
            if (Files.exists(path)) {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                BetterConfig parsed = GSON.fromJson(json, BetterConfig.class);
                if (parsed != null) {
                    instance = parsed;
                }
            } else {
                save();
            }
            if (instance.configKeyCandidates == null || instance.configKeyCandidates.isEmpty()) {
                instance.configKeyCandidates = new ArrayList<>(List.of(
                        "CTRL_SHIFT_R", "CTRL_SHIFT_O", "CTRL_SHIFT_P", "CTRL_SHIFT_K", "CTRL_SHIFT_J"));
            }
        } catch (IOException | JsonSyntaxException e) {
            BetterCore.LOG.warn("BetterCore config unreadable, using defaults", e);
        }
    }

    public static void save() {
        Path path = file();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            BetterCore.LOG.warn("BetterCore could not save config to {}", path, e);
        }
    }
}
