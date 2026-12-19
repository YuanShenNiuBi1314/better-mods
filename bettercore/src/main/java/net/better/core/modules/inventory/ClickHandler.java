package net.better.core.modules.inventory;

import com.mojang.logging.LogUtils;
import net.better.core.api.BetterConfig;
import net.better.core.api.client.Keys;
import net.better.core.net.BetterNetwork;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.slf4j.Logger;

/** Ctrl+Shift+left click inside the player inventory asks the server to sort. */
public final class ClickHandler {
    private static final Logger LOG = LogUtils.getLogger();

    private ClickHandler() {
    }

    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0) {
            return;
        }
        Screen screen = event.getScreen();
        boolean inventoryPage = screen instanceof InventoryScreen
                || (screen instanceof AbstractContainerScreen<?> container && container.getMenu() instanceof InventoryMenu);
        if (!inventoryPage) {
            return;
        }
        // Raw key state is authoritative: MouseButtonEvent modifiers can be empty when the
        // click is synthesised, and we must not eat a plain left click in that case.
        boolean ctrl = Keys.controlDown() || event.getMouseButtonEvent().hasControlDown();
        boolean shift = Keys.shiftDown() || event.getMouseButtonEvent().hasShiftDown();
        if (BetterConfig.get().debugLog) {
            LOG.info("[BetterInventory] inventory left click at {},{} raw ctrl={} shift={} event ctrl={} shift={}",
                    event.getMouseX(), event.getMouseY(), Keys.controlDown(), Keys.shiftDown(),
                    event.getMouseButtonEvent().hasControlDown(), event.getMouseButtonEvent().hasShiftDown());
        }
        if (!ctrl || !shift) {
            return;
        }
        event.setCanceled(true);
        if (BetterConfig.get().debugLog) {
            LOG.info("[BetterInventory] transfer request sent from click");
        }
        ClientPacketDistributor.sendToServer(BetterNetwork.transferRequest());
    }

}
