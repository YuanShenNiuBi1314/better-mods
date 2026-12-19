package net.better.core;

import com.mojang.logging.LogUtils;
import net.better.core.api.BetterConfig;
import net.better.core.api.GroupStore;
import net.better.core.net.BetterNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * BetterCore - shared foundation for the "Better" mod series.
 *
 * <p>It owns the parts that must never conflict with other mods: the group model,
 * the on-disk group store, container binding discovery and the item transfer engine.
 * Feature mods (BetterInventory, future Better* mods) depend on this API instead of
 * re-implementing it, so a single registry controls every binding and no two of our
 * mods ever fight over the same container.</p>
 */
@Mod(BetterCore.MODID)
public final class BetterCore {
    public static final String MODID = "bettercore";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LogUtils.getLogger();

    public BetterCore(IEventBus modBus, ModContainer container) {
        BetterConfig.load();
        GroupStore.load();
        BetterNetwork.register(modBus);
        BetterNetwork.registerGameEvents(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        LOG.info("BetterCore {} ready: {} groups loaded", VERSION, GroupStore.groups().size());
    }
}
