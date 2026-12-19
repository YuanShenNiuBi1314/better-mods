package net.better.core.modules.path;

import net.better.core.api.client.Keys;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** HUD overlay: bright green malus numbers per node plus the red ideal route. */
public final class PathOverlay {
    private static final int LABEL_LIMIT = 700;

    private PathOverlay() {
    }

    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!PathConfig.get().enabled || minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (minecraft.screen != null) {
            return;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        if (camera == null || !camera.isInitialized()) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        Matrix4f matrix = new Matrix4f(minecraft.gameRenderer.getProjectionMatrix(minecraft.options.fov().get()));
        matrix.mul(new Matrix4f().rotation(camera.rotation()));
        net.minecraft.world.phys.Vec3 camPos = camera.getPosition();
        double camX = camPos.x;
        double camY = camPos.y;
        double camZ = camPos.z;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        Font font = minecraft.font;
        boolean showZero = PathConfig.get().showZero;
        int labels = 0;
        int nonzero = 0;
        int visible = 0;

        for (int iy = 0; iy < PathScan.ny && labels < LABEL_LIMIT; iy++) {
            int y = PathScan.originY - PathScan.vertical + iy;
            for (int ix = 0; ix < PathScan.nx && labels < LABEL_LIMIT; ix++) {
                int x = PathScan.originX - PathScan.radius + ix;
                for (int iz = 0; iz < PathScan.nz && labels < LABEL_LIMIT; iz++) {
                    float value = PathScan.malus[iy][ix][iz];
                    if (value < 0.0f) {
                        continue;
                    }
                    if (value > 0.0f) {
                        nonzero++;
                    }
                    if (value == 0.0f && !showZero) {
                        continue;
                    }
                    if (!PathScanStandable.check(iy, ix, iz)) {
                        continue;
                    }
                    int z = PathScan.originZ - PathScan.radius + iz;
                    double[] screen = project(matrix, camX, camY, camZ, x + 0.5, y + 0.01, z + 0.5, width, height);
                    if (screen == null) {
                        continue;
                    }
                    String label = format(value);
                    int color = value >= 8.0f ? 0xFF3CFF3C : 0xFF8CFF8C;
                    graphics.drawString(font, label, (int) Math.round(screen[0] - font.width(label) / 2.0), (int) Math.round(screen[1] - font.lineHeight / 2.0), color, true);
                    labels++;
                    visible++;
                }
            }
        }

        drawRoute(graphics, matrix, camX, camY, camZ, width, height);

        int line = 6;
        boolean hint = visible == 0;
        graphics.fill(4, 4, Math.min(width - 4, 380), hint ? 64 : 52, 0x70101010);
        graphics.drawString(font, "更好寻路 · 视角 " + PathMob.name(PathScan.profileIndex)
                + " · 亮绿=寻路惩罚值" + (PathConfig.get().showRoute ? " · 红色=理想路线" : " · 路线已关闭"),
                9, line, 0xFFE8FFE8, true);
        line += 12;
        PathConfig config = PathConfig.get();
        graphics.drawString(font, "[" + Keys.pretty(config.claimedToggle) + "] 开关  ["
                + Keys.pretty(config.claimedCycle) + "] 视角  ["
                + Keys.pretty(config.claimedRoute) + "] 路线", 9, line, 0xFFC8E8C8, true);
        line += 12;
        if (!PathScan.note.isEmpty()) {
            graphics.drawString(font, PathScan.note, 9, line, 0xFFFFD880, true);
            line += 12;
        }
        if (hint) {
            graphics.drawString(font, "视野内惩罚值都是 0：/betterpath zeros 可显示 0，看向方块可看红色路线", 9, line, 0xFFFFD880, true);
        }
    }

    private static void drawRoute(GuiGraphics graphics, Matrix4f matrix,
            double camX, double camY, double camZ, int width, int height) {
        List<int[]> path = PathScan.PATH;
        if (path.size() < 2) {
            return;
        }
        double[] previous = null;
        int segment = 0;
        for (int[] node : path) {
            double[] screen = project(matrix, camX, camY, camZ,
                    node[0] + 0.5, node[1] + 0.01, node[2] + 0.5, width, height);
            if (screen == null) {
                previous = null;
                continue;
            }
            if (previous != null) {
                dottedLine(graphics, previous[0], previous[1], screen[0], screen[1], 0xFFE83838, 2, 1.0);
                if (segment % 4 == 0) {
                    arrowHead(graphics, previous[0], previous[1], screen[0], screen[1]);
                }
                segment++;
            }
            previous = screen;
        }
        double[] start = project(matrix, camX, camY, camZ,
                path.get(0)[0] + 0.5, path.get(0)[1] + 0.02, path.get(0)[2] + 0.5, width, height);
        if (start != null) {
            graphics.fill((int) start[0] - 3, (int) start[1] - 3, (int) start[0] + 3, (int) start[1] + 3, 0xFFFF4040);
        }
    }

    private static void arrowHead(GuiGraphics graphics, double x0, double y0, double x1, double y1) {
        double angle = Math.atan2(y1 - y0, x1 - x0);
        for (int side = -1; side <= 1; side += 2) {
            double arm = angle + Math.PI + side * 0.42;
            double ax = x1 + Math.cos(arm) * 9.0;
            double ay = y1 + Math.sin(arm) * 9.0;
            dottedLine(graphics, x1, y1, ax, ay, 0xFFFF6A6A, 2, 1.0);
        }
    }

    private static void dottedLine(GuiGraphics graphics, double x0, double y0, double x1, double y1,
            int color, int thickness, double step) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.001) {
            return;
        }
        int steps = (int) Math.max(1.0, length / step);
        int half = Math.max(1, thickness / 2);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int px = (int) Math.round(x0 + dx * t);
            int py = (int) Math.round(y0 + dy * t);
            graphics.fill(px - half, py - half, px + half, py + half, color);
        }
    }

    /** Projects a world point; null when behind the camera. */
    private static double[] project(Matrix4f matrix, double camX, double camY, double camZ,
            double x, double y, double z, int width, int height) {
        Vector4f vec = new Vector4f((float) (x - camX), (float) (y - camY), (float) (z - camZ), 1.0f);
        matrix.transform(vec);
        if (vec.w <= 0.001f) {
            return null;
        }
        float ndcX = vec.x / vec.w;
        float ndcY = vec.y / vec.w;
        double screenX = (ndcX * 0.5 + 0.5) * width;
        double screenY = (1.0 - (ndcY * 0.5 + 0.5)) * height;
        if (screenX < -80 || screenX > width + 80 || screenY < -80 || screenY > height + 80) {
            return null;
        }
        return new double[]{screenX, screenY};
    }

    private static String format(float value) {
        if (Math.abs(value - Math.round(value)) < 0.0001f) {
            return Integer.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /** Reads the same criteria the A* uses. */
    private static final class PathScanStandable {
        static boolean check(int iy, int ix, int iz) {
            net.minecraft.world.level.pathfinder.PathType type = PathScan.types[iy][ix][iz];
            return type != net.minecraft.world.level.pathfinder.PathType.OPEN
                    && type != net.minecraft.world.level.pathfinder.PathType.BLOCKED;
        }
    }
}
