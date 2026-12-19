package net.better.core.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HangingSignBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Finds every container a player currently has bound to a group name.
 *
 * <p>Inventory: shulker boxes and Sophisticated Backpacks whose anvil name equals a
 * group name. World: chests / copper chests / ender chests with a plain (not hanging)
 * sign attached whose first line equals a group name.</p>
 */
public final class BindingResolver {
    private BindingResolver() {
    }

    public static Map<String, List<ContainerTarget>> resolve(Player player) {
        Map<String, List<ContainerTarget>> bindings = new LinkedHashMap<>();
        collectInventory(player, bindings);
        collectWorld(player, bindings);
        return bindings;
    }

    private static void add(Map<String, List<ContainerTarget>> bindings, String groupKey, ContainerTarget target) {
        if (groupKey == null || groupKey.isBlank()) {
            return;
        }
        bindings.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(target);
    }

    private static void collectInventory(Player player, Map<String, List<ContainerTarget>> bindings) {
        Inventory inventory = player.getInventory();
        int slots = Math.min(inventory.getContainerSize(), 36);
        for (int i = 0; i < slots; i++) {
            collectCarried(player, bindings, i);
        }
        // 副手（槽 40）拿着的潜影盒/背包同样算已命名的容器。
        if (inventory.getContainerSize() > 40) {
            collectCarried(player, bindings, 40);
        }
    }

    private static void collectCarried(Player player, Map<String, List<ContainerTarget>> bindings, int i) {
        Inventory inventory = player.getInventory();
        ItemStack stack = inventory.getItem(i);
        if (stack.isEmpty()) {
            return;
        }
        boolean shulker = isShulkerBox(stack);
        boolean backpack = BackpackCompat.isBackpack(stack);
        if (!shulker && !backpack) {
            return;
        }
        String name = ItemUtil.firstLine(stack.getHoverName());
        Optional<Group> group = GroupRegistry.byName(name);
        if (group.isEmpty()) {
            return;
        }
        if (shulker) {
            add(bindings, group.get().key(), new ShulkerTarget(player, i, group.get().key()));
        } else {
            add(bindings, group.get().key(), new BackpackTarget(player, i, group.get().key()));
        }
    }

    private static void collectWorld(Player player, Map<String, List<ContainerTarget>> bindings) {
        Level level = player.level();
        BlockPos origin = player.blockPosition();
        int radius = Math.max(2, BetterConfig.get().scanRadius);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    Block block = state.getBlock();
                    boolean ender = isEnderChest(block);
                    boolean barrel = block instanceof BarrelBlock;
                    boolean chest = block instanceof ChestBlock || barrel || isCopperChest(block);
                    if (!ender && !chest) {
                        continue;
                    }
                    if (barrel && !BetterConfig.get().allowBarrels) {
                        continue;
                    }
                    BlockEntity blockEntity = level.getBlockEntity(pos);
                    // An ender chest block entity is not a Container: its contents belong to the
                    // player's own ender inventory, so only real block containers need one here.
                    Container container = ender ? null : (blockEntity instanceof Container c ? c : null);
                    if (!ender && container == null) {
                        continue;
                    }
                    List<String> signNames = findAttachedSignNames(level, pos);
                    if (signNames.isEmpty()) {
                        continue;
                    }
                    Set<String> groupKeys = new LinkedHashSet<>();
                    for (String signName : signNames) {
                        GroupRegistry.byName(signName).ifPresent(group -> groupKeys.add(group.key()));
                    }
                    // 牌子上写的不是任何已知组别：静默忽略，不提示。
                    if (groupKeys.isEmpty()) {
                        continue;
                    }
                    // 同一个容器贴了多个不同组别的牌子：警告一次，该容器本次不生效，也不崩溃。
                    if (groupKeys.size() > 1) {
                        warnSignConflict(player, pos, groupKeys);
                        continue;
                    }
                    String groupKey = groupKeys.iterator().next();
                    if (ender) {
                        add(bindings, groupKey, new EnderTarget(player.getEnderChestInventory(), groupKey));
                    } else {
                        add(bindings, groupKey, new BlockTarget(container, pos, groupKey));
                    }
                }
            }
        }
    }

    /**
     * 只认"贴在容器本身上"的墙式告示牌：牌子必须贴在容器的侧面上，
     * 也就是牌子的朝向正好背对容器。立牌、悬挂牌、以及放在旁边的牌子一律不算。
     */
    public static List<String> findAttachedSignNames(Level level, BlockPos containerPos) {
        List<String> names = new ArrayList<>();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos signPos = containerPos.relative(direction);
            BlockState signState = level.getBlockState(signPos);
            if (!(signState.getBlock() instanceof net.minecraft.world.level.block.WallSignBlock)) {
                continue;
            }
            if (!signState.hasProperty(net.minecraft.world.level.block.WallSignBlock.FACING)
                    || signState.getValue(net.minecraft.world.level.block.WallSignBlock.FACING) != direction) {
                // 朝向不是背对容器，说明它是贴在别的方块上的。
                continue;
            }
            BlockEntity signEntity = level.getBlockEntity(signPos);
            if (!(signEntity instanceof SignBlockEntity sign)) {
                continue;
            }
            String name = readSignName(sign);
            if (!name.isBlank()) {
                names.add(name);
            }
        }
        return names;
    }

    /** 每个玩家+坐标 15 秒内最多提示一次，避免每次整理刷屏。 */
    private static final Map<String, Long> SIGN_WARNED = new java.util.concurrent.ConcurrentHashMap<>();

    private static void warnSignConflict(Player player, BlockPos pos, Set<String> groupKeys) {
        String id = player.getUUID() + "@" + pos.toShortString();
        long now = System.currentTimeMillis();
        Long last = SIGN_WARNED.get(id);
        if (last != null && now - last < 15000L) {
            return;
        }
        if (SIGN_WARNED.size() > 512) {
            SIGN_WARNED.clear();
        }
        SIGN_WARNED.put(id, now);
        Map<String, Group> known = GroupRegistry.byKey();
        String names = String.join(" / ", groupKeys.stream()
                .map(key -> {
                    Group group = known.get(key);
                    return group == null ? key : group.name;
                })
                .toList());
        player.sendSystemMessage(Component.literal("更好背包：" + pos.toShortString()
                + " 上贴了多个组别的告示牌（" + names + "），已忽略该容器，本次不转移。"));
    }

    public static String readSignName(SignBlockEntity sign) {
        SignTextSlot[] order = new SignTextSlot[]{SignTextSlot.FRONT, SignTextSlot.BACK};
        for (SignTextSlot slot : order) {
            SignText text = sign.getText(slot);
            if (text == null) {
                continue;
            }
            List<Component> messages = text.getMessages(false);
            if (messages == null) {
                continue;
            }
            for (Component message : messages) {
                if (message == null) {
                    continue;
                }
                String line = ItemUtil.stripFormatting(message.getString()).trim();
                if (!line.isEmpty()) {
                    return line;
                }
            }
        }
        return "";
    }

    public static boolean isShulkerBox(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        String id = ItemUtil.idString(stack);
        return id.contains("shulker_box");
    }

    private static boolean isEnderChest(Block block) {
        return BuiltIds.idOf(block).equals("minecraft:ender_chest");
    }

    private static boolean isCopperChest(Block block) {
        String id = BuiltIds.idOf(block);
        return id.contains("copper_chest");
    }

    /** Tiny holder so the resolver does not depend on client-only registry helpers. */
    private static final class BuiltIds {
        private static String idOf(Block block) {
            var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
            return key == null ? "" : key.toString();
        }
    }
}
