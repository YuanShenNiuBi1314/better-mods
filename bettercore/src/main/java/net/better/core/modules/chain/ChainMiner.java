package net.better.core.modules.chain;

import java.util.ArrayList;
import java.util.List;
import net.better.core.api.BetterChat;
import net.better.core.api.BlockRules;
import net.better.core.api.ItemUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * Feature 1: area mining. The mined block is the centre of the front face of an
 * N x N x N cube, and the cube extends away from the player. Only the stone family
 * is touched; ores (and everything else) are left alone.
 */
public final class ChainMiner {
    /** Guard against re-entering our own destroyBlock calls. */
    private static boolean busy = false;

    private ChainMiner() {
    }

    private static boolean isStone(BlockState state) {
        return BlockRules.isStoneFamily(state);
    }

    private static boolean isPickaxe(ItemStack stack) {
        return !stack.isEmpty() && ItemUtil.path(stack).endsWith("_pickaxe");
    }

    public static void onBreak(BreakBlockEvent event) {
        if (busy) {
            return;
        }
        ChainConfig config = ChainConfig.get();
        if (!config.mineEnabled) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player player = event.getPlayer();
        if (!(player instanceof ServerPlayer sp) || sp.isSpectator()) {
            return;
        }
        BlockPos origin = event.getPos();
        if (!isStone(level.getBlockState(origin))) {
            return;
        }
        ItemStack tool = sp.getMainHandItem();
        if (!isPickaxe(tool)) {
            return;
        }
        int n = config.size;
        if ((n & 1) == 0) {
            n = Math.max(1, n - 1);
        }
        if (n <= 1) {
            return;
        }
        int half = (n - 1) / 2;

        // Direction from the player's eye to the mined block, snapped to one axis.
        Vec3 look = new Vec3(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5)
                .subtract(sp.getEyePosition());
        int dx = 0;
        int dy = 0;
        int dz = 0;
        double ax = Math.abs(look.x);
        double ay = Math.abs(look.y);
        double az = Math.abs(look.z);
        if (ax >= ay && ax >= az) {
            dx = look.x >= 0.0 ? 1 : -1;
        } else if (ay >= az) {
            dy = look.y >= 0.0 ? 1 : -1;
        } else {
            dz = look.z >= 0.0 ? 1 : -1;
        }

        List<BlockPos> targets = new ArrayList<>();
        for (int step = 0; step < n; step++) {
            for (int a = -half; a <= half; a++) {
                for (int b = -half; b <= half; b++) {
                    int x = origin.getX() + dx * step;
                    int y = origin.getY() + dy * step;
                    int z = origin.getZ() + dz * step;
                    if (dx != 0) {
                        y += a;
                        z += b;
                    } else if (dy != 0) {
                        x += a;
                        z += b;
                    } else {
                        x += a;
                        y += b;
                    }
                    BlockPos pos = new BlockPos(x, y, z);
                    if (isStone(level.getBlockState(pos))) {
                        targets.add(pos);
                    }
                }
            }
        }
        if (targets.size() <= 1) {
            return;
        }

        // "Deduct durability as normal; if not enough, message and do nothing."
        if (!sp.isCreative() && tool.isDamageableItem()) {
            int remaining = tool.getMaxDamage() - tool.getDamageValue();
            if (remaining < targets.size()) {
                event.setCanceled(true);
                if (config.notifyChat) {
                    BetterChat.send(sp, "更好连锁：工具剩余耐久 " + remaining
                            + "，本区域需要 " + targets.size() + " 点，本次连锁未生效");
                }
                return;
            }
        }

        // Take over from vanilla and break every target through the normal game mode,
        // which spawns drops, plays sounds and damages the tool just like a hand break.
        event.setCanceled(true);
        busy = true;
        try {
            for (BlockPos pos : targets) {
                if (!sp.isAlive()) {
                    break;
                }
                if (!isStone(level.getBlockState(pos))) {
                    continue;
                }
                sp.gameMode.destroyBlock(pos);
            }
        } finally {
            busy = false;
        }
    }
}
