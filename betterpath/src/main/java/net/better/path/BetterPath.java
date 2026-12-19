package net.better.path;

import net.better.core.bootstrap.PathBootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(value = "betterpath", dist = {Dist.CLIENT}, depends = {"bettercore"})
public final class BetterPath {
    public BetterPath(IEventBus modBus, ModContainer container) {
        PathBootstrap.init(modBus, container);
    }
}
