package net.better.core.modules.chain;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.better.core.api.BetterChat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Feature 3: when the light level at the player's feet is 0, place a torch from the
 * inventory on the block under the player's feet. Does nothing while in water.
 */
public final class AutoTorch {
    private static final Map<UUID, Long> WARNED = new ConcurrentHashMap<>();

    private AutoTorch() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        ChainConfig config = ChainConfig.get();
        if (!config.torchEnabled || sp.isSpectator()) {
            return;
        }
        ServerLevel level = sp.serverLevel();
        BlockPos feet = sp.blockPosition();
        if (sp.isInWater() || !level.getFluidState(feet).isEmpty()) {
            return;
        }
        if (level.getBrightness(LightLayer.BLOCK, feet) != 0) {
            return;
        }
        if (level.getRawBrightness(feet, 0) != 0) {
            return;
        }
        BlockPos below = feet.below();
        BlockState belowState = level.getBlockState(below);
        if (!belowState.isFaceSturdy(level, below, Direction.UP)) {
            return;
        }
        if (!level.getBlockState(feet).isAir()) {
            return;
        }
        if (!level.mayInteract(sp, feet)) {
            return;
        }
        int slot = -1;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack stack = sp.getInventory().getItem(i);
            if (stack.getItem() == Items.TORCH) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            long now = System.currentTimeMillis();
            long last = WARNED.getOrDefault(sp.getUUID(), 0L);
            if (config.notifyChat && now - last > 10000L) {
                WARNED.put(sp.getUUID(), now);
                if (WARNED.size() > 512) {
                    WARNED.clear();
                }
                BetterChat.send(sp, "更好连锁：光照为 0，但背包里没有火把");
            }
            return;
        }
        sp.getInventory().getItem(slot).shrink(1);
        level.setBlock(feet, Blocks.TORCH.defaultBlockState(), 3);
    }
}
