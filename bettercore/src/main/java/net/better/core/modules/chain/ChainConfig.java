package net.better.core.modules.chain;

import net.better.core.bootstrap.ChainBootstrap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;

/** Tiny JSON config for BetterChain. No third party config library on purpose. */
public final class ChainConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ChainConfig instance = new ChainConfig();

    public int version = 1;
    /** Area mining (feature 1), toggled with /betterchain mine on|off. */
    public boolean mineEnabled = false;
    /** Cube side length for area mining. Only odd sizes are used. */
    public int size = 3;
    /** One-click farmland tilling (feature 2), on by default. */
    public boolean farmEnabled = true;
    /** Horizontal radius around the clicked block for one-click farmland. */
    public int farmRadius = 2;
    /** Auto torch at light level 0 (feature 3). */
    public boolean torchEnabled = false;
    public boolean notifyChat = true;

    public static ChainConfig get() {
        return instance;
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(ChainBootstrap.MODID).resolve("config.json");
    }

    public static void load() {
        Path path = file();
        try {
            if (Files.exists(path)) {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                ChainConfig parsed = GSON.fromJson(json, ChainConfig.class);
                if (parsed != null) {
                    instance = parsed;
                }
            } else {
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
            }
            instance.repair();
        } catch (IOException | JsonSyntaxException e) {
            ChainBootstrap.LOG.warn("BetterChain config unreadable, using defaults", e);
        }
    }

    private void repair() {
        if (size < 1) {
            size = 1;
        }
        if (size > 9) {
            size = 9;
        }
        if ((size & 1) == 0) {
            size = Math.max(1, size - 1);
        }
        farmRadius = Math.max(0, Math.min(8, farmRadius));
    }

    public static void save() {
        Path path = file();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ChainBootstrap.LOG.warn("BetterChain could not save config to {}", path, e);
        }
    }
}
