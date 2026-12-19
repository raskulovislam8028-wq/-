package dev.hexlite;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Draw a pattern on a hex grid by holding the left mouse button and dragging through points.
 * Releasing the button sends the pattern to the server, which runs it on your stack.
 * Mouse state is polled every frame so no mouse-event signatures are needed.
 */
public class CastScreen extends Screen {
    private static final int R = 4;          // grid radius
    private static final double SIZE = 24;   // pixels between neighbouring points
    private static final int[][] DIRS = {{1, 0}, {0, 1}, {-1, 1}, {-1, 0}, {0, -1}, {1, -1}};
    private static final String[] TURN = {"w", "e", "d", "s", "a", "q"};

    private final List<int[]> path = new ArrayList<>();
    private final Set<Long> usedEdges = new HashSet<>();
    private boolean drawing = false;
    private double lastMx, lastMy;
    private boolean haveLast = false;

    public CastScreen() {
        super(Text.literal("Staff"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        if (ClientPlayNetworking.canSend(CastPayload.ID)) {
            ClientPlayNetworking.send(new CastPayload(true, ""));
        }
    }

    private double px(int q, int r) { return width / 2.0 + SIZE * (q + r / 2.0); }
    private double py(int q, int r) { return height / 2.0 + SIZE * (Math.sqrt(3) / 2.0 * r); }

    private static boolean inGrid(int q, int r) {
        return Math.abs(q) <= R && Math.abs(r) <= R && Math.abs(q + r) <= R;
    }

    private static int dirIndex(int[] a, int[] b) {
        for (int i = 0; i < 6; i++) {
            if (a[0] + DIRS[i][0] == b[0] && a[1] + DIRS[i][1] == b[1]) return i;
        }
        return -1;
    }

    private static long edgeKey(int[] a, int[] b) {
        long k1 = ((long) (a[0] + 16) << 8) | (a[1] + 16);
        long k2 = ((long) (b[0] + 16) << 8) | (b[1] + 16);
        long lo = Math.min(k1, k2), hi = Math.max(k1, k2);
        return (lo << 16) | hi;
    }

    private int[] nearestPoint(double mx, double my) {
        int[] best = null;
        double bestD = SIZE * 0.38;
        for (int q = -R; q <= R; q++) {
            for (int r = -R; r <= R; r++) {
                if (!inGrid(q, r)) continue;
                double d = Math.hypot(mx - px(q, r), my - py(q, r));
                if (d < bestD) {
                    bestD = d;
                    best = new int[]{q, r};
                }
            }
        }
        return best;
    }

    private void feed(double mx, double my) {
        int[] p = nearestPoint(mx, my);
        if (p == null) return;
        if (path.isEmpty()) {
            path.add(p);
            return;
        }
        int[] last = path.get(path.size() - 1);
        if (last[0] == p[0] && last[1] == p[1]) return;
        if (dirIndex(last, p) < 0) return;
        long key = edgeKey(last, p);
        if (usedEdges.contains(key)) return;
        usedEdges.add(key);
        path.add(p);
    }

    private String signature() {
        StringBuilder sb = new StringBuilder();
        int prev = -1;
        for (int i = 1; i < path.size(); i++) {
            int d = dirIndex(path.get(i - 1), path.get(i));
            if (prev >= 0) sb.append(TURN[((d - prev) % 6 + 6) % 6]);
            prev = d;
        }
        return sb.toString();
    }

    private void line(DrawContext ctx, double x1, double y1, double x2, double y2, int color) {
        double len = Math.hypot(x2 - x1, y2 - y1);
        int steps = Math.max(1, (int) (len / 1.5));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int x = (int) Math.round(x1 + (x2 - x1) * t);
            int y = (int) Math.round(y1 + (y2 - y1) * t);
            ctx.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        long handle = MinecraftClient.getInstance().getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!haveLast) {
            lastMx = mouseX;
            lastMy = mouseY;
            haveLast = true;
        }
        if (down) {
            if (!drawing) {
                drawing = true;
                path.clear();
                usedEdges.clear();
            }
            double dist = Math.hypot(mouseX - lastMx, mouseY - lastMy);
            int steps = Math.max(1, (int) (dist / 3));
            for (int i = 1; i <= steps; i++) {
                double t = (double) i / steps;
                feed(lastMx + (mouseX - lastMx) * t, lastMy + (mouseY - lastMy) * t);
            }
        } else if (drawing) {
            drawing = false;
            if (path.size() >= 2 && ClientPlayNetworking.canSend(CastPayload.ID)) {
                ClientPlayNetworking.send(new CastPayload(false, signature()));
            }
            path.clear();
            usedEdges.clear();
        }
        lastMx = mouseX;
        lastMy = mouseY;

        // grid
        for (int q = -R; q <= R; q++) {
            for (int r = -R; r <= R; r++) {
                if (!inGrid(q, r)) continue;
                int x = (int) Math.round(px(q, r)), y = (int) Math.round(py(q, r));
                ctx.fill(x - 2, y - 2, x + 2, y + 2, 0xFF8A8AA8);
            }
        }
        // current path
        for (int i = 1; i < path.size(); i++) {
            int[] a = path.get(i - 1), b = path.get(i);
            line(ctx, px(a[0], a[1]), py(a[0], a[1]), px(b[0], b[1]), py(b[0], b[1]), 0xFFC77DFF);
        }
        if (drawing && !path.isEmpty()) {
            int[] l = path.get(path.size() - 1);
            line(ctx, px(l[0], l[1]), py(l[0], l[1]), mouseX, mouseY, 0x88C77DFF);
        }

        // info
        String sig = signature();
        String match = path.size() >= 2 ? Patterns.name(sig) : null;
        ctx.drawTextWithShadow(textRenderer, "Hold left mouse, drag through points, release to cast. Esc to close.", 8, 8, 0xFFFFFFFF);
        if (path.size() >= 2) {
            ctx.drawTextWithShadow(textRenderer, "Pattern: " + (sig.isEmpty() ? "(single stroke)" : sig)
                    + (match != null ? "  =  " + match : "  =  ???"), 8, 20, 0xFFFFD27F);
        }
        ctx.drawTextWithShadow(textRenderer, "w straight  e 60 right  d 120 right  q 60 left  a 120 left", 8, height - 14, 0xFFAAAAAA);

        int y = 40;
        for (Patterns.Entry e : Patterns.BY_SIG.values()) {
            String s = e.sig().isEmpty() ? "-" : e.sig();
            ctx.drawTextWithShadow(textRenderer, s + "  " + e.name() + ": " + e.desc(), 8, y, 0xFFB8B8D8);
            y += 10;
        }
    }
}
