package net.better.core.modules.path;

import java.util.Arrays;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/**
 * The bio view: one representative entity per profile. A dummy (never added to the
 * level) supplies {@code getPathfindingMalus}, so every number shown is exactly what
 * that mob A* would pay for the node.
 */
public final class PathMob {
    public record Profile(String name, EntityType<?> type) {
    }

    public static final Profile[] PROFILES = {
        new Profile("村民", EntityTypes.VILLAGER),
        new Profile("苦力怕", EntityTypes.CREEPER),
        new Profile("僵尸", EntityTypes.ZOMBIE),
        new Profile("骷髅", EntityTypes.SKELETON),
        new Profile("铁傀儡", EntityTypes.IRON_GOLEM),
        new Profile("牛", EntityTypes.COW),
    };

    private static Level cachedLevel;
    private static final Mob[] CACHE = new Mob[PROFILES.length];

    private PathMob() {
    }

    public static String name(int index) {
        return PROFILES[Math.floorMod(index, PROFILES.length)].name();
    }

    public static Mob get(int index, Level level) {
        if (level != cachedLevel) {
            cachedLevel = level;
            Arrays.fill(CACHE, null);
        }
        int i = Math.floorMod(index, PROFILES.length);
        Mob mob = CACHE[i];
        if (mob == null || mob.level() != level) {
            Entity entity = PROFILES[i].type().create(level, EntitySpawnReason.MOB_SUMMONED);
            mob = entity instanceof Mob m ? m : null;
            CACHE[i] = mob;
        }
        return mob;
    }
}
