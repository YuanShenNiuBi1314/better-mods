package net.better.core.modules.chain;

import java.util.ArrayList;
import java.util.List;
import net.better.core.api.BetterChat;
import net.better.core.api.BlockRules;
import net.better.core.api.ItemUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Feature 2: right-click ground with a hoe to till a square of farmland at once. */
public final class ChainFarmer {
    private ChainFarmer() {
    }

    private static boolean isHoe(ItemStack stack) {
        return !stack.isEmpty() && ItemUtil.path(stack).endsWith("_hoe");
    }

    private static boolean tillable(BlockState state) {
        return BlockRules.isArableGround(state);
    }

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        ChainConfig config = ChainConfig.get();
        if (!config.farmEnabled) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.isSpectator()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ItemStack tool = event.getItemStack();
        if (!isHoe(tool)) {
            return;
        }
        BlockPos origin = event.getPos();
        if (!tillable(level.getBlockState(origin))) {
            return;
        }
        int radius = config.farmRadius;
        List<BlockPos> targets = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos pos = origin.offset(dx, 0, dz);
                if (tillable(level.getBlockState(pos)) && level.getBlockState(pos.above()).isAir()) {
                    targets.add(pos);
                }
            }
        }
        if (targets.size() <= 1) {
            return; // Vanilla handles the single block.
        }
        if (!sp.isCreative() && tool.isDamageableItem()) {
            int remaining = tool.getMaxDamage() - tool.getDamageValue();
            if (remaining < targets.size()) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
                if (config.notifyChat) {
                    BetterChat.send(sp, "更好连锁：工具剩余耐久 " + remaining
                            + "，一键耕地需要 " + targets.size() + " 点，本次未生效");
                }
                return;
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        for (BlockPos pos : targets) {
            BlockState state = level.getBlockState(pos);
            if (!tillable(state) || !level.getBlockState(pos.above()).isAir()) {
                continue;
            }
            level.setBlock(pos, Blocks.FARMLAND.defaultBlockState(), 3);
            tool.hurtAndBreak(1, level, sp, ignored -> {
            });
        }
    }
}
