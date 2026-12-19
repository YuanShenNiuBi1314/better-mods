package net.better.core.bootstrap;

import com.google.gson.Gson;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.better.core.api.BetterChat;
import net.better.core.modules.chain.AutoTorch;
import net.better.core.modules.chain.ChainConfig;
import net.better.core.modules.chain.ChainFarmer;
import net.better.core.modules.chain.ChainMiner;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

/**
 * BetterChain ("better chain supplement") of the Better series:
 * area mining, one-click farmland and automatic torches in complete darkness.
 */
public final class ChainBootstrap {
    public static final String MODID = "betterchain";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LogUtils.getLogger();

    public static void init(IEventBus modBus, ModContainer container) {
        ChainConfig.load();
        NeoForge.EVENT_BUS.addListener(ChainMiner::onBreak);
        NeoForge.EVENT_BUS.addListener(ChainFarmer::onRightClick);
        NeoForge.EVENT_BUS.addListener(AutoTorch::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(ChainBootstrap::registerCommands);
        LOG.info("BetterChain {} ready", VERSION);
    }

    private static void msg(CommandSourceStack source, String text) {
        BetterChat.command(source, "更好连锁：" + text);
    }

    private static int status(CommandSourceStack source) {
        ChainConfig c = ChainConfig.get();
        msg(source, "连锁挖矿 " + (c.mineEnabled ? "开" : "关") + " · 尺寸 " + c.size
                + " · 一键耕地 " + (c.farmEnabled ? "开" : "关") + " 半径 " + c.farmRadius
                + " · 自动火把 " + (c.torchEnabled ? "开" : "关"));
        return 1;
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("betterchain")
                .executes(context -> status(context.getSource()))
                .then(Commands.literal("status").executes(context -> status(context.getSource())))
                .then(Commands.literal("mine")
                        .executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.mineEnabled = !c.mineEnabled;
                            ChainConfig.save();
                            msg(context.getSource(), "连锁挖矿" + (c.mineEnabled ? "已开启" : "已关闭"));
                            return 1;
                        })
                        .then(Commands.literal("on").executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.mineEnabled = true;
                            ChainConfig.save();
                            msg(context.getSource(), "连锁挖矿已开启");
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.mineEnabled = false;
                            ChainConfig.save();
                            msg(context.getSource(), "连锁挖矿已关闭");
                            return 1;
                        })))
                .then(Commands.literal("size")
                        .then(Commands.argument("value", IntegerArgumentType.integer(1, 9))
                                .executes(context -> {
                                    int value = IntegerArgumentType.getInteger(context, "value");
                                    if ((value & 1) == 0) {
                                        value = Math.max(1, value - 1);
                                    }
                                    ChainConfig c = ChainConfig.get();
                                    c.size = value;
                                    ChainConfig.save();
                                    msg(context.getSource(), "连锁尺寸已设为 " + value + "（边长，奇数）");
                                    return 1;
                                })))
                .then(Commands.literal("farm")
                        .executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.farmEnabled = !c.farmEnabled;
                            ChainConfig.save();
                            msg(context.getSource(), "一键耕地" + (c.farmEnabled ? "已开启" : "已关闭"));
                            return 1;
                        })
                        .then(Commands.literal("on").executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.farmEnabled = true;
                            ChainConfig.save();
                            msg(context.getSource(), "一键耕地已开启");
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.farmEnabled = false;
                            ChainConfig.save();
                            msg(context.getSource(), "一键耕地已关闭");
                            return 1;
                        })))
                .then(Commands.literal("farmradius")
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 8))
                                .executes(context -> {
                                    ChainConfig c = ChainConfig.get();
                                    c.farmRadius = IntegerArgumentType.getInteger(context, "value");
                                    ChainConfig.save();
                                    msg(context.getSource(), "一键耕地半径已设为 " + c.farmRadius + "（边长 " + (2 * c.farmRadius + 1) + "）");
                                    return 1;
                                })))
                .then(Commands.literal("torch")
                        .executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.torchEnabled = !c.torchEnabled;
                            ChainConfig.save();
                            msg(context.getSource(), "自动火把" + (c.torchEnabled ? "已开启" : "已关闭"));
                            return 1;
                        })
                        .then(Commands.literal("on").executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.torchEnabled = true;
                            ChainConfig.save();
                            msg(context.getSource(), "自动火把已开启");
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(context -> {
                            ChainConfig c = ChainConfig.get();
                            c.torchEnabled = false;
                            ChainConfig.save();
                            msg(context.getSource(), "自动火把已关闭");
                            return 1;
                        })))
                .then(Commands.literal("help").executes(context -> {
                    CommandSourceStack s = context.getSource();
                    msg(s, "/betterchain mine [on|off] · size <1-9> · farm [on|off] · farmradius <0-8> · torch [on|off]");
                    return 1;
                })));
    }
}
