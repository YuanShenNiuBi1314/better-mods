package net.better.core.modules.path;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Samples the pathfinding malus of every node around the player for one mob profile and
 * runs a small 3D A* for the red "ideal route" overlay.
 */
public final class PathScan {
    public static boolean enabled;
    public static int profileIndex;
    public static int radius = 8;
    public static int vertical = 2;
    public static int originX;
    public static int originY;
    public static int originZ;
    public static int nx;
    public static int ny;
    public static int nz;
    /** malus[iy][ix][iz], -1 means the node is blocked for this mob. */
    public static float[][][] malus = new float[0][0][0];
    public static PathType[][][] types = new PathType[0][0][0];
    /** World coordinates (x, y, z) of the ideal route, from start to goal. */
    public static final List<int[]> PATH = new ArrayList<>();
    public static String note = "";
    public static boolean dirty = true;

    private static Level level;
    private static int ticks;
    private static boolean firstScan = true;

    private PathScan() {
    }

    public static void requestRescan() {
        dirty = true;
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            PATH.clear();
            return;
        }
        PathConfig config = PathConfig.get();
        radius = Math.max(3, Math.min(24, config.radius));
        vertical = Math.max(0, Math.min(6, config.vertical));
        enabled = config.enabled;
        if (minecraft.level != level) {
            level = minecraft.level;
            dirty = true;
        }
        if (!enabled) {
            return;
        }
        ticks++;
        if (dirty || firstScan || ticks >= 20) {
            ticks = 0;
            firstScan = false;
            dirty = false;
            scan(minecraft);
        }
    }

    public static void rescanNow(Minecraft minecraft) {
        dirty = true;
        ticks = 0;
        if (minecraft.player != null && minecraft.level != null) {
            scan(minecraft);
            dirty = false;
        }
    }

    private static void scan(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        Mob mob = PathMob.get(profileIndex, minecraft.level);
        if (mob == null) {
            note = "无法创建该生物视角";
            return;
        }
        originX = minecraft.player.getBlockX();
        originY = minecraft.player.getBlockY();
        originZ = minecraft.player.getBlockZ();
        nx = radius * 2 + 1;
        ny = vertical * 2 + 1;
        nz = nx;
        float[][][] newMalus = new float[ny][nx][nz];
        PathType[][][] newTypes = new PathType[ny][nx][nz];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int iy = 0; iy < ny; iy++) {
            int y = originY - vertical + iy;
            for (int ix = 0; ix < nx; ix++) {
                int x = originX - radius + ix;
                for (int iz = 0; iz < nz; iz++) {
                    int z = originZ - radius + iz;
                    pos.set(x, y, z);
                    PathType type = WalkNodeEvaluator.getPathTypeStatic(mob, pos);
                    newTypes[iy][ix][iz] = type;
                    newMalus[iy][ix][iz] = mob.getPathfindingMalus(type);
                }
            }
        }
        malus = newMalus;
        types = newTypes;
        computeRoute(minecraft);
    }

    private static void computeRoute(Minecraft minecraft) {
        PATH.clear();
        PathConfig config = PathConfig.get();
        if (!config.showRoute) {
            note = "红色路线：已关闭";
            return;
        }
        HitResult hit = minecraft.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            note = "看向一个方块，红线会从那里规划到你的位置";
            return;
        }
        BlockPos clicked = blockHit.getBlockPos();
        BlockPos[] candidates = {clicked.above(), clicked, clicked.relative(blockHit.getDirection())};
        int[] start = null;
        for (BlockPos candidate : candidates) {
            int[] local = toLocal(candidate);
            if (local != null && standable(local[0], local[1], local[2])) {
                start = local;
                break;
            }
        }
        if (start == null) {
            note = "目标方块附近没有可站立点（在扫描范围内？）";
            return;
        }
        int[] goal = bestNode(minecraft.player.getBlockX(), minecraft.player.getBlockY(), minecraft.player.getBlockZ());
        if (goal == null) {
            note = "你脚下不是可站立点";
            return;
        }
        List<int[]> route = astar(start, goal);
        if (route == null || route.isEmpty()) {
            note = "没有可行的红色路线（被阻挡或超出扫描范围）";
            return;
        }
        for (int[] local : route) {
            PATH.add(new int[]{originX - radius + local[0], originY - vertical + local[1], originZ - radius + local[2]});
        }
        note = "";
    }

    private static int[] toLocal(BlockPos pos) {
        int ix = pos.getX() - (originX - radius);
        int iy = pos.getY() - (originY - vertical);
        int iz = pos.getZ() - (originZ - radius);
        if (ix < 0 || ix >= nx || iy < 0 || iy >= ny || iz < 0 || iz >= nz) {
            return null;
        }
        return new int[]{ix, iy, iz};
    }

    private static boolean standable(int ix, int iy, int iz) {
        if (ix < 0 || ix >= nx || iy < 0 || iy >= ny || iz < 0 || iz >= nz) {
            return false;
        }
        PathType type = types[iy][ix][iz];
        float value = malus[iy][ix][iz];
        return value >= 0.0f && type != PathType.OPEN && type != PathType.BLOCKED;
    }

    private static int[] bestNode(int x, int y, int z) {
        int[][] offsets = {{0, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        for (int[] offset : offsets) {
            int[] local = toLocal(new BlockPos(x + offset[0], y + offset[1], z + offset[2]));
            if (local != null && standable(local[0], local[1], local[2])) {
                return local;
            }
        }
        return null;
    }

    /** Small 3D A*: 8 horizontal directions x {up one, level, down one}. */
    private static List<int[]> astar(int[] start, int[] goal) {
        int size = nx * ny * nz;
        float[] g = new float[size];
        float[] f = new float[size];
        boolean[] closed = new boolean[size];
        int[] came = new int[size];
        java.util.Arrays.fill(g, Float.MAX_VALUE);
        java.util.Arrays.fill(came, -1);
        int startIndex = index(start[0], start[1], start[2]);
        int goalIndex = index(goal[0], goal[1], goal[2]);
        g[startIndex] = 0.0f;
        f[startIndex] = heuristic(start, goal);
        java.util.PriorityQueue<int[]> open = new java.util.PriorityQueue<>((a, b) -> Float.compare(f[a[0]], f[b[0]]));
        open.add(new int[]{startIndex});
        int[][] dirs = new int[24][];
        int cursor = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                for (int dy = -1; dy <= 1; dy++) {
                    dirs[cursor++] = new int[]{dx, dy, dz};
                }
            }
        }
        while (!open.isEmpty()) {
            int current = open.poll()[0];
            if (closed[current]) {
                continue;
            }
            closed[current] = true;
            if (current == goalIndex) {
                return reconstruct(came, current);
            }
            int iz = current % nz;
            int t = current / nz;
            int ix = t % nx;
            int iy = t / nx;
            for (int[] dir : dirs) {
                int nix = ix + dir[0];
                int niy = iy + dir[1];
                int niz = iz + dir[2];
                if (!standable(nix, niy, niz)) {
                    continue;
                }
                int next = index(nix, niy, niz);
                if (closed[next]) {
                    continue;
                }
                float step = (float) Math.sqrt(dir[0] * dir[0] + dir[2] * dir[2]);
                step += Math.max(0.0f, malus[niy][nix][niz]);
                if (dir[1] > 0) {
                    step += 0.3f;
                } else if (dir[1] < 0) {
                    step += 0.1f;
                }
                float tentative = g[current] + step;
                if (tentative < g[next]) {
                    g[next] = tentative;
                    came[next] = current;
                    int[] node = {nnix(nix), niy, niz};
                    f[next] = tentative + heuristic(node, goal);
                    open.add(new int[]{next});
                }
            }
        }
        return null;
    }

    private static int nnix(int ix) {
        return ix;
    }

    private static float heuristic(int[] a, int[] b) {
        int dx = a[0] - b[0];
        int dy = a[1] - b[1];
        int dz = a[2] - b[2];
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static int index(int ix, int iy, int iz) {
        return (iy * nx + ix) * nz + iz;
    }

    private static List<int[]> reconstruct(int[] came, int current) {
        List<int[]> reversed = new ArrayList<>();
        while (current >= 0) {
            int iz = current % nz;
            int t = current / nz;
            int ix = t % nx;
            int iy = t / nx;
            reversed.add(new int[]{ix, iy, iz});
            current = came[current];
        }
        List<int[]> route = new ArrayList<>(reversed.size());
        for (int i = reversed.size() - 1; i >= 0; i--) {
            route.add(reversed.get(i));
        }
        return route;
    }
}
