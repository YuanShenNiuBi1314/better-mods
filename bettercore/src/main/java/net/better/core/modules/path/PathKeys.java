package net.better.core.modules.path;

import java.util.List;
import net.better.core.api.BetterChat;
import net.better.core.api.client.Keys;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Runtime key claiming: no KeyMapping is registered, so nothing fights other mods.
 * The probing / parsing itself lives in the BetterCore {@link Keys} facade so every
 * Better mod behaves the same on every supported game version.
 */
public final class PathKeys {
    private static boolean probed;
    private static boolean toggleWasDown;
    private static boolean cycleWasDown;
    private static boolean routeWasDown;

    private PathKeys() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            probed = false;
            toggleWasDown = false;
            cycleWasDown = false;
            routeWasDown = false;
            return;
        }
        if (!probed) {
            probed = true;
            probe(minecraft);
        }
        int screenOpen = minecraft.gui.screen() == null ? 0 : 1;
        boolean toggle = Keys.isDown(PathConfig.get().claimedToggle);
        boolean cycle = Keys.isDown(PathConfig.get().claimedCycle);
        boolean route = Keys.isDown(PathConfig.get().claimedRoute);
        if (screenOpen == 0) {
            if (toggle && !toggleWasDown) {
                setEnabled(minecraft, !PathConfig.get().enabled);
            }
            if (cycle && !cycleWasDown) {
                cycleProfile(minecraft);
            }
            if (route && !routeWasDown) {
                toggleRoute(minecraft);
            }
        }
        toggleWasDown = toggle;
        cycleWasDown = cycle;
        routeWasDown = route;
        PathScan.tick(minecraft);
    }

    public static void setEnabled(Minecraft minecraft, boolean value) {
        PathConfig config = PathConfig.get();
        config.enabled = value;
        PathConfig.save();
        PathScan.enabled = value;
        PathScan.requestRescan();
        if (value) {
            PathScan.rescanNow(minecraft);
        }
        chat(minecraft, value
                ? "更好寻路：显示已开启，当前视角 " + PathMob.name(PathScan.profileIndex)
                        + "，亮绿数字=该生物的寻路惩罚值"
                : "更好寻路：显示已关闭");
    }

    public static void cycleProfile(Minecraft minecraft) {
        int count = PathMob.PROFILES.length;
        PathScan.profileIndex = (PathScan.profileIndex + 1) % count;
        PathScan.requestRescan();
        if (PathConfig.get().enabled) {
            PathScan.rescanNow(minecraft);
        }
        chat(minecraft, "更好寻路：视角切换为 " + PathMob.name(PathScan.profileIndex)
                + "（数字=该生物在方块上的寻路代价，无数字的平地代价为 0）");
    }

    public static void toggleRoute(Minecraft minecraft) {
        PathConfig config = PathConfig.get();
        config.showRoute = !config.showRoute;
        PathConfig.save();
        PathScan.requestRescan();
        if (config.enabled) {
            PathScan.rescanNow(minecraft);
        }
        chat(minecraft, config.showRoute
                ? "更好寻路：红色理想路线已开启（看向起点方块，终点是你脚下）"
                : "更好寻路：红色理想路线已关闭");
    }

    private static void probe(Minecraft minecraft) {
        PathConfig config = PathConfig.get();
        config.claimedToggle = claim(minecraft, "开关显示", config.claimedToggle, config.toggleCandidates);
        config.claimedCycle = claim(minecraft, "切换视角", config.claimedCycle, config.cycleCandidates);
        config.claimedRoute = claim(minecraft, "路线开关", config.claimedRoute, config.routeCandidates);
        PathConfig.save();
        if (!config.notifyChat || !config.announceHotkeys) {
            return;
        }
        StringBuilder message = new StringBuilder("更好寻路：");
        boolean first = true;
        first = append(message, first, config.claimedToggle, "开关显示");
        first = append(message, first, config.claimedCycle, "切换视角");
        append(message, first, config.claimedRoute, "路线开关");
        if (message.length() > 10) {
            chat(minecraft, message.toString() + "（也可用 /betterpath 命令）");
        }
        if (config.enabled) {
            chat(minecraft, "更好寻路：当前已启用，视角 " + PathMob.name(PathScan.profileIndex));
        }
    }

    private static boolean append(StringBuilder builder, boolean first, String combo, String label) {
        if (combo == null || combo.isEmpty()) {
            return first;
        }
        if (!first) {
            builder.append("，");
        }
        builder.append(Keys.pretty(combo)).append(' ').append(label);
        return false;
    }

    private static String claim(Minecraft minecraft, String label, String saved, List<String> candidates) {
        String picked = Keys.claim(minecraft, saved, candidates);
        if (picked.isEmpty()) {
            chat(minecraft, "更好寻路：" + label + "的候选热键都被占用，请用 /betterpath 命令操作");
        }
        return picked;
    }

    public static void chat(Minecraft minecraft, String message) {
        if (minecraft.player != null) {
            BetterChat.send(minecraft.player, message);
        }
    }
}
