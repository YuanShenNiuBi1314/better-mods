package net.better.core.bootstrap;

import com.mojang.logging.LogUtils;
import net.better.core.api.BetterChat;
import net.better.core.net.BetterNetwork;
import net.better.core.modules.inventory.ClickHandler;
import net.better.core.modules.inventory.GroupScreen;
import net.better.core.modules.inventory.Hotkeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * BetterInventory - the player facing half of the Better series.
 *
 * <p>It owns no item logic itself: groups, bindings and the transfer engine live in
 * BetterCore, so future "Better*" mods share one implementation instead of fighting
 * over the same keys or inventing their own container scanning.</p>
 */
public final class InventoryBootstrap {
    public static final String MODID = "betterinventory";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LogUtils.getLogger();

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, new IConfigScreenFactory() {
            @Override
            public Screen createScreen(ModContainer modContainer, Screen parent) {
                return new GroupScreen(parent);
            }
        });
        NeoForge.EVENT_BUS.addListener(Hotkeys::onClientTick);
        NeoForge.EVENT_BUS.addListener(ClickHandler::onMousePressed);
        NeoForge.EVENT_BUS.addListener(InventoryBootstrap::registerClientCommands);
        LOG.info("BetterInventory {} ready", VERSION);
    }

    /**
     * Fallback entry point: when another mod steals every candidate hotkey, the player can
     * still reach the group editor by typing {@code /betterinventory} in chat.
     */
    private static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("betterinventory")
                .executes(context -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    minecraft.setScreenAndShow(new GroupScreen(null));
                    return 1;
                })
                .then(Commands.literal("transfer").executes(context -> {
                    ClientPacketDistributor.sendToServer(BetterNetwork.transferRequest());
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft.player != null) {
                        BetterChat.send(minecraft.player, "更好背包：已请求整理物品栏");
                    }
                    return 1;
                })));
    }
}
