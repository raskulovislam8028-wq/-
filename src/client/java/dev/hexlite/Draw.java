package dev.hexlite;

import net.minecraft.client.gui.DrawContext;
import java.util.*;

final class Draw {

    private static final int[][] DIRS = {
        {1, 0}, {0, 1}, {-1, 1},
        {-1, 0}, {0, -1}, {1, -1}
    };

    private static final Map<String, double[][]> CACHE =
        new HashMap<>();

    private Draw() {}

    static void line(DrawContext ctx, double x1, double y1,
                     double x2, double y2, int color) {
        double len = Math.hypot(x2 - x1, y2 - y1);
        int steps = Math.max(1, (int) (len / 1.5));

        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int x = (int) Math.round(x1 + (x2 - x1) * t);
            int y = (int) Math.round(y1 + (y2 - y1) * t);
            ctx.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    static void frame(DrawContext ctx, int x1, int y1,
                      int x2, int y2, int color) {
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, y2 - 1, x2, y2, color);
        ctx.fill(x1, y1, x1 + 1, y2, color);
        ctx.fill(x2 - 1, y1, x2, y2, color);
    }

    static void corner(DrawContext ctx, int x, int y,
                       int dx, int dy, int color) {
        line(ctx, x, y, x + dx * 8, y, color);
        line(ctx, x, y, x, y + dy * 8, color);
        line(ctx, x, y + dy * 4,
             x + dx * 4, y, color);
    }

    static void emblem(DrawContext ctx, int x, int y,
                       int size, int color) {
        line(ctx, x, y - size, x + size, y, color);
        line(ctx, x + size, y, x, y + size, color);
        line(ctx, x, y + size, x - size, y, color);
        line(ctx, x - size, y, x, y - size, color);
    }

    static void mini(DrawContext ctx, String sig,
                     int cx, int cy, double s) {
        mini(ctx, sig, cx, cy, s,
             0xFFC77DFF, 0xFF1D9E75);
    }

    static void mini(DrawContext ctx, String sig,
                     int cx, int cy, double s,
                     int color, int startColor) {
        if (sig == null) return;

        double[][] pts = CACHE.computeIfAbsent(
            sig, Draw::points
        );

        for (int i = 1; i < pts.length; i++) {
            line(ctx,
                cx + pts[i - 1][0] * s,
                cy + pts[i - 1][1] * s,
                cx + pts[i][0] * s,
                cy + pts[i][1] * s, color);
        }

        int sx = (int) Math.round(cx + pts[0][0] * s);
        int sy = (int) Math.round(cy + pts[0][1] * s);
        int ex = (int) Math.round(
            cx + pts[pts.length - 1][0] * s);
        int ey = (int) Math.round(
            cy + pts[pts.length - 1][1] * s);

        ctx.fill(sx - 2, sy - 2, sx + 2, sy + 2, startColor);
        ctx.fill(ex - 1, ey - 1, ex + 1, ey + 1, 0xFFD85A30);
    }

    private static long edgeKey(int[] a, int[] b) {
        long k1 = ((long) (a[0] + 16) << 8) | (a[1] + 16);
        long k2 = ((long) (b[0] + 16) << 8) | (b[1] + 16);
        return (Math.min(k1, k2) << 16) | Math.max(k1, k2);
    }

    private static double[][] points(String sig) {
        for (int start = 0; start < 6; start++) {
            List<int[]> pts = new ArrayList<>();
            Set<Long> used = new HashSet<>();
            int[] cur = {0, 0};
            pts.add(cur);
            int d = start;
            boolean ok = true;

            for (int i = 0; i <= sig.length(); i++) {
                if (i > 0) {
                    char ch = sig.charAt(i - 1);
                    int off = ch == 'e' ? 1 :
                              ch == 'd' ? 2 :
                              ch == 'a' ? 4 :
                              ch == 'q' ? 5 : 0;
                    d = (d + off) % 6;
                }

                int[] nxt = {
                    cur[0] + DIRS[d][0],
                    cur[1] + DIRS[d][1]
                };

                if (!used.add(edgeKey(cur, nxt))) {
                    ok = false;
                    break;
                }

                pts.add(nxt);
                cur = nxt;
            }

            if (!ok) continue;

            double[][] out = new double[pts.size()][2];
            double minx = 1e9, maxx = -1e9;
            double miny = 1e9, maxy = -1e9;

            for (int i = 0; i < out.length; i++) {
                int[] p = pts.get(i);
                double x = p[0] + p[1] / 2.0;
                double y = p[1] * Math.sqrt(3) / 2.0;

                out[i][0] = x;
                out[i][1] = y;

                minx = Math.min(minx, x);
                maxx = Math.max(maxx, x);
                miny = Math.min(miny, y);
                maxy = Math.max(maxy, y);
            }

            double cx = (minx + maxx) / 2;
            double cy = (miny + maxy) / 2;

            for (double[] o : out) {
                o[0] -= cx;
                o[1] -= cy;
            }

            return out;
        }

        return new double[][]{{0, 0}};
    }
}
