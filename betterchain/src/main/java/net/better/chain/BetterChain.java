package net.better.chain;

import net.better.core.bootstrap.ChainBootstrap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(value = "betterchain", depends = {"bettercore"})
public final class BetterChain {
    public BetterChain(IEventBus modBus, ModContainer container) {
        ChainBootstrap.init(modBus, container);
    }
}
