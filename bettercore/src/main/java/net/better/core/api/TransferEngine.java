package net.better.core.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Moves matching inventory items into every bound container of their group. */
public final class TransferEngine {
    private TransferEngine() {
    }

    public record Result(int moved, int containers, List<String> details) {
        public String message() {
            if (containers == 0) {
                return "更好背包：附近没有已命名的容器（把潜影盒/背包用铁砧改名，或在箱子旁放一个写了组别名的告示牌）";
            }
            if (moved == 0) {
                return "更好背包：找到 " + containers + " 个容器，但没有可转移的物品";
            }
            return "更好背包：已转移 " + moved + " 件物品到 " + containers + " 个容器（" + String.join("、", details) + "）";
        }
    }

    public static Result run(Player player) {
        Map<String, List<ContainerTarget>> bindings = BindingResolver.resolve(player);
        if (bindings.isEmpty()) {
            return new Result(0, 0, List.of());
        }
        int containerCount = 0;
        for (List<ContainerTarget> targets : bindings.values()) {
            containerCount += targets.size();
        }
        Inventory inventory = player.getInventory();
        int slots = BetterConfig.get().transferHotbar ? Math.min(inventory.getContainerSize(), 36) : Math.min(inventory.getContainerSize(), 27);
        Set<Integer> keepSlots = ToolKeeper.keepSlots(inventory, slots);
        Map<String, Integer> perGroup = new LinkedHashMap<>();
        int total = 0;
        for (int i = 0; i < slots; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (BindingResolver.isShulkerBox(stack) || BackpackCompat.isBackpack(stack)) {
                continue;
            }
            Group group = GroupRegistry.match(stack);
            if (group == null) {
                continue;
            }
            if ("TOOL_ARMOR".equals(group.rule) && keepSlots.contains(i)) {
                continue;
            }
            List<ContainerTarget> targets = bindings.get(group.key());
            if (targets == null || targets.isEmpty()) {
                continue;
            }
            for (ContainerTarget target : targets) {
                if (stack.isEmpty()) {
                    break;
                }
                if (!target.valid()) {
                    continue;
                }
                int moved = target.insert(stack);
                if (moved > 0) {
                    total += moved;
                    perGroup.merge(group.name, moved, Integer::sum);
                }
            }
            if (stack.isEmpty()) {
                inventory.setItem(i, ItemStack.EMPTY);
            } else {
                inventory.setItem(i, stack);
            }
        }
        for (List<ContainerTarget> targets : bindings.values()) {
            for (ContainerTarget target : targets) {
                target.flush();
            }
        }
        inventory.setChanged();
        List<String> details = new ArrayList<>();
        perGroup.forEach((name, amount) -> details.add(name + " " + amount));
        return new Result(total, containerCount, details);
    }

    /** Convenience for other Better mods: transfer only one group. */
    public static int transferGroup(Player player, Group group) {
        if (group == null) {
            return 0;
        }
        Map<String, List<ContainerTarget>> bindings = BindingResolver.resolve(player);
        List<ContainerTarget> targets = bindings.get(group.key());
        if (targets == null || targets.isEmpty()) {
            return 0;
        }
        Inventory inventory = player.getInventory();
        int slots = Math.min(inventory.getContainerSize(), 36);
        Set<Integer> keepSlots = ToolKeeper.keepSlots(inventory, slots);
        int total = 0;
        for (int i = 0; i < slots; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !group.matches(stack)) {
                continue;
            }
            if ("TOOL_ARMOR".equals(group.rule) && keepSlots.contains(i)) {
                continue;
            }
            for (ContainerTarget target : targets) {
                if (stack.isEmpty()) {
                    break;
                }
                total += target.insert(stack);
            }
            inventory.setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        for (ContainerTarget target : targets) {
            target.flush();
        }
        inventory.setChanged();
        return total;
    }
}
