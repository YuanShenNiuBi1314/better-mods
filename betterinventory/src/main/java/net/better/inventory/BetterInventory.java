package net.better.inventory;

import net.better.core.bootstrap.InventoryBootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(value = "betterinventory", dist = {Dist.CLIENT}, depends = {"bettercore"})
public final class BetterInventory {
    public BetterInventory(IEventBus modBus, ModContainer container) {
        InventoryBootstrap.init(modBus, container);
    }
}
