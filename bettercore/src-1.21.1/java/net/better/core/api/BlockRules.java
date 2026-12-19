package net.better.core.api;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Version boundary for block classification rules shared by Better mods. */
public final class BlockRules {
    /**
     * Blocks that count as "plain stone work" for area mining. Ores are deliberately
     * absent, so a vein is never touched by the chain.
     */
    private static final Set<String> STONE_FAMILY = Set.of(
            "stone", "deepslate", "tuff", "granite", "diorite", "andesite",
            "calcite", "basalt", "smooth_basalt", "blackstone", "dripstone_block",
            "netherrack", "end_stone");

    private BlockRules() {
    }

    public static String path(BlockState state) {
        if (state == null) {
            return "";
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id == null ? "" : id.getPath();
    }

    /** Stone, deepslate, tuff, granite, diorite, andesite, basalt, blackstone, end stone... */
    public static boolean isStoneFamily(BlockState state) {
        return state != null && !state.isAir() && STONE_FAMILY.contains(path(state));
    }

    /** Ground that a hoe can turn into farmland. */
    public static boolean isArableGround(BlockState state) {
        if (state == null) {
            return false;
        }
        return state.getBlock() == Blocks.GRASS_BLOCK
                || state.getBlock() == Blocks.DIRT
                || state.getBlock() == Blocks.ROOTED_DIRT;
    }
}
