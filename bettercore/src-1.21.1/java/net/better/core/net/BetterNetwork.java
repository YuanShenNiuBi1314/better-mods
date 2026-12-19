package net.better.core.net;

import net.better.core.api.Group;
import net.better.core.api.GroupService;
import net.better.core.api.TransferEngine;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * One small payload for every Better mod: a numeric action plus a short text argument.
 * Mutations and transfers run on the logical server; the client only asks and renders.
 */
public final class BetterNetwork {
    public static final int ACTION_TRANSFER = 0;
    public static final int ACTION_ADD_ITEM = 1;
    public static final int ACTION_REMOVE_ITEM = 2;
    public static final int ACTION_CREATE_GROUP = 3;
    public static final int ACTION_DELETE_GROUP = 4;
    public static final int ACTION_SYNC = 5;
    public static final int ACTION_REQUEST_SYNC = 6;

    private BetterNetwork() {
    }

    public record Packet(int action, String text) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Packet> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("bettercore", "action"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Packet> CODEC = StreamCodec.of(
                (RegistryFriendlyByteBuf buf, Packet packet) -> {
                    buf.writeVarInt(packet.action());
                    buf.writeUtf(packet.text());
                },
                (RegistryFriendlyByteBuf buf) -> new Packet(buf.readVarInt(), buf.readUtf()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            PayloadRegistrar registrar = event.registrar("1").optional();
            registrar.playBidirectional(Packet.TYPE, Packet.CODEC, (packet, context) -> {
                if (context.flow() == PacketFlow.SERVERBOUND) {
                    BetterNetwork.handleServer(packet, context);
                } else {
                    BetterNetwork.handleClient(packet, context);
                }
            });
        });
    }

    public static void registerGameEvents(IEventBus gameBus) {
        gameBus.addListener(EventPriority.NORMAL, BetterNetwork::onLogin);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new Packet(ACTION_SYNC, GroupService.toJson()));
        }
    }

    public static Packet transferRequest() {
        return new Packet(ACTION_TRANSFER, "");
    }

    public static Packet addItemRequest(String group, String itemId) {
        return new Packet(ACTION_ADD_ITEM, group + "|" + itemId);
    }

    public static Packet removeItemRequest(String group, String itemId) {
        return new Packet(ACTION_REMOVE_ITEM, group + "|" + itemId);
    }

    public static Packet createGroupRequest(String name) {
        return new Packet(ACTION_CREATE_GROUP, name);
    }

    public static Packet deleteGroupRequest(String group) {
        return new Packet(ACTION_DELETE_GROUP, group);
    }

    public static Packet syncRequest() {
        return new Packet(ACTION_REQUEST_SYNC, "");
    }

    private static void handleServer(Packet packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                applyServer(serverPlayer, packet);
            }
        });
    }

    private static void handleClient(Packet packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (packet.action() == ACTION_SYNC) {
                net.better.core.api.ClientGroupCache.apply(packet.text());
            }
        });
    }

    private static void applyServer(ServerPlayer player, Packet packet) {
        switch (packet.action()) {
            case ACTION_TRANSFER -> {
                TransferEngine.Result result = TransferEngine.run(player);
                if (shouldNotify()) {
                    player.sendSystemMessage(Component.literal(result.message()));
                }
            }
            case ACTION_REQUEST_SYNC -> syncAll();
            case ACTION_CREATE_GROUP -> {
                Group group = GroupService.create(packet.text());
                if (shouldNotify()) {
                    player.sendSystemMessage(Component.literal(group == null
                            ? "更好背包：组别名无效或已存在（" + packet.text() + "）"
                            : "更好背包：已新建组别 " + group.name));
                }
                syncAll();
            }
            case ACTION_DELETE_GROUP -> {
                boolean removed = GroupService.delete(packet.text());
                if (shouldNotify()) {
                    player.sendSystemMessage(Component.literal(removed
                            ? "更好背包：已删除组别 " + packet.text()
                            : "更好背包：未找到组别 " + packet.text()));
                }
                syncAll();
            }
            case ACTION_ADD_ITEM -> {
                String[] parts = split(packet.text());
                boolean added = GroupService.addItem(parts[0], parts[1]);
                if (shouldNotify()) {
                    player.sendSystemMessage(Component.literal(added
                            ? "更好背包：" + parts[1] + " 已加入 " + parts[0]
                            : "更好背包：未能加入 " + parts[1] + "（重复、无效或组别不存在）"));
                }
                syncAll();
            }
            case ACTION_REMOVE_ITEM -> {
                String[] parts = split(packet.text());
                boolean removed = GroupService.removeItem(parts[0], parts[1]);
                if (shouldNotify()) {
                    player.sendSystemMessage(Component.literal(removed
                            ? "更好背包：" + parts[1] + " 已从 " + parts[0] + " 移除"
                            : "更好背包：" + parts[1] + " 不在 " + parts[0] + " 中"));
                }
                syncAll();
            }
            default -> {
            }
        }
    }

    private static String[] split(String text) {
        int bar = text.indexOf('|');
        if (bar < 0) {
            return new String[]{text, ""};
        }
        return new String[]{text.substring(0, bar), text.substring(bar + 1)};
    }

    private static boolean shouldNotify() {
        return true;
    }

    public static void syncAll() {
        var players = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (players == null) {
            return;
        }
        for (ServerPlayer player : players.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, new Packet(ACTION_SYNC, GroupService.toJson()));
        }
    }
}
