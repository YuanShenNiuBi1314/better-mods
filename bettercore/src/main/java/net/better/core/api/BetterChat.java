package net.better.core.api;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Version boundary for player-visible messages. Feature modules call this instead of
 * touching Component / sendSystemMessage directly, so a future Minecraft version only
 * has to be adapted here.
 */
public final class BetterChat {
    private BetterChat() {
    }

    public static void send(Player player, String message) {
        if (player != null) {
            player.sendSystemMessage(Component.literal(message));
        }
    }

    public static void command(CommandSourceStack source, String message) {
        if (source != null) {
            source.sendSuccess(() -> Component.literal(message), false);
        }
    }
}
