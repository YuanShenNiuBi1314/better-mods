package net.better.core.modules.inventory;

import java.util.List;
import net.better.core.api.BetterChat;
import net.better.core.api.BetterConfig;
import net.better.core.api.client.Keys;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Claims the config screen combo at runtime instead of hard binding it.
 *
 * <p>Every candidate is probed against other mods' key mappings through the shared
 * {@link Keys} facade; the first free one is claimed, written back to config.json and
 * announced in chat, so a player who installs another mod that already uses a combo
 * still gets a working key and is told which one was picked.</p>
 */
public final class Hotkeys {
    private static String claimed = "";
    private static boolean probed = false;
    private static boolean wasDown = false;

    private Hotkeys() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            wasDown = false;
            return;
        }
        if (!probed) {
            probed = true;
            claimed = claim(minecraft);
            BetterConfig config = BetterConfig.get();
            if (!claimed.isEmpty() && config.announceHotkeys && config.notifyChat) {
                BetterChat.send(minecraft.player,
                        "更好背包：在背包界面按住 Ctrl+Shift 左键点击任意格可一键转移（也可输入 /betterinventory transfer）");
            }
        }
        if (claimed.isEmpty()) {
            return;
        }
        boolean down = Keys.isDown(claimed);
        if (down && !wasDown && minecraft.gui.screen() == null) {
            minecraft.setScreenAndShow(new GroupScreen(null));
        }
        wasDown = down;
    }

    private static String claim(Minecraft minecraft) {
        BetterConfig config = BetterConfig.get();
        List<String> candidates = config.configKeyCandidates;
        if (config.claimedConfigKey != null && !config.claimedConfigKey.isEmpty()
                && candidates != null && candidates.contains(config.claimedConfigKey)) {
            if (Keys.keyOf(config.claimedConfigKey) > 0 && !Keys.occupied(minecraft, config.claimedConfigKey)) {
                if (config.announceHotkeys && config.notifyChat) {
                    BetterChat.send(minecraft.player, "更好背包：配置界面热键 " + Keys.pretty(config.claimedConfigKey));
                }
                return config.claimedConfigKey;
            }
        }
        if (candidates != null && !candidates.isEmpty()) {
            String preferred = candidates.get(0);
            for (int i = 0; i < candidates.size(); i++) {
                String candidate = candidates.get(i);
                if (Keys.keyOf(candidate) <= 0 || Keys.occupied(minecraft, candidate)) {
                    continue;
                }
                config.claimedConfigKey = candidate;
                BetterConfig.save();
                if (config.announceHotkeys && config.notifyChat) {
                    if (i == 0) {
                        BetterChat.send(minecraft.player, "更好背包：配置界面热键 " + Keys.pretty(candidate)
                                + "（也可输入 /betterinventory 打开）");
                    } else {
                        BetterChat.send(minecraft.player, "更好背包：" + Keys.pretty(preferred)
                                + " 已被其他模组占用，配置界面改用 " + Keys.pretty(candidate));
                    }
                }
                return candidate;
            }
        }
        if (config.notifyChat) {
            BetterChat.send(minecraft.player, "更好背包：候选热键都被占用，请输入 /betterinventory 打开配置界面");
        }
        return "";
    }
}
