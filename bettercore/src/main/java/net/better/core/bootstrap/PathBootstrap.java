package net.better.core.bootstrap;

import com.mojang.logging.LogUtils;
import net.better.core.modules.path.PathConfig;
import net.better.core.modules.path.PathKeys;
import net.better.core.modules.path.PathMob;
import net.better.core.modules.path.PathOverlay;
import net.better.core.modules.path.PathScan;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * BetterPath - the pathfinding malus / ideal route visualiser of the Better series.
 *
 * <p>It only reads the vanilla path system: the same BlockState -> PathType conversion and
 * the same per-mob malus table the A* uses, so the numbers match what the game really
 * charges without touching or copying any of it.</p>
 */
public final class PathBootstrap {
    public static final String MODID = "betterpath";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LogUtils.getLogger();

    public static void init(IEventBus modBus, ModContainer container) {
        PathConfig.load();
        PathScan.enabled = PathConfig.get().enabled;
        PathScan.profileIndex = 0;
        NeoForge.EVENT_BUS.addListener(PathKeys::onClientTick);
        NeoForge.EVENT_BUS.addListener(PathOverlay::onRenderGui);
        NeoForge.EVENT_BUS.addListener(PathBootstrap::registerClientCommands);
        LOG.info("BetterPath {} ready", VERSION);
    }

    /** Fallback when every candidate key is taken by another mod. */
    private static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("betterpath")
                .executes(context -> {
                    PathKeys.setEnabled(Minecraft.getInstance(), !PathConfig.get().enabled);
                    return 1;
                })
                .then(Commands.literal("on").executes(context -> {
                    PathKeys.setEnabled(Minecraft.getInstance(), true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(context -> {
                    PathKeys.setEnabled(Minecraft.getInstance(), false);
                    return 1;
                }))
                .then(Commands.literal("profile").executes(context -> {
                    PathKeys.cycleProfile(Minecraft.getInstance());
                    return 1;
                }))
                .then(Commands.literal("route").executes(context -> {
                    PathKeys.toggleRoute(Minecraft.getInstance());
                    return 1;
                }))
                .then(Commands.literal("zeros").executes(context -> {
                    PathConfig config = PathConfig.get();
                    config.showZero = !config.showZero;
                    PathConfig.save();
                    PathScan.rescanNow(Minecraft.getInstance());
                    PathKeys.chat(Minecraft.getInstance(), "更好寻路：0 值方块" + (config.showZero ? "已显示" : "已隐藏"));
                    return 1;
                }))
                .then(Commands.literal("radius").then(Commands.argument("value", IntegerArgumentType.integer(3, 24))
                        .executes(context -> {
                            PathConfig config = PathConfig.get();
                            config.radius = IntegerArgumentType.getInteger(context, "value");
                            PathConfig.save();
                            PathScan.rescanNow(Minecraft.getInstance());
                            PathKeys.chat(Minecraft.getInstance(), "更好寻路：扫描半径已设为 " + config.radius);
                            return 1;
                        })))
                .then(Commands.literal("profiles").executes(context -> {
                    StringBuilder names = new StringBuilder();
                    for (PathMob.Profile profile : PathMob.PROFILES) {
                        if (names.length() > 0) {
                            names.append(" / ");
                        }
                        names.append(profile.name());
                    }
                    PathKeys.chat(Minecraft.getInstance(), "更好寻路：可选视角 " + names
                            + "，当前 " + PathMob.name(PathScan.profileIndex));
                    return 1;
                })));
    }
}
