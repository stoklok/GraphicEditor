package ua.kpi.graphedit.service;

final class ShapeRasterizer {

    interface Plot {
        void plot(int x, int y);
    }

    private ShapeRasterizer() { }

    static int margin(int width) {
        return width / 2 + 1;
    }

    static void line(int x1, int y1, int x2, int y2, int width, Plot p) {
        int dx = Math.abs(x2 - x1), dy = -Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1, sy = y1 < y2 ? 1 : -1;
        int err = dx + dy;
        int x = x1, y = y1;
        while (true) {
            stamp(x, y, width, p);
            if (x == x2 && y == y2) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x += sx; }
            if (e2 <= dx) { err += dx; y += sy; }
        }
    }

    static void rect(int x1, int y1, int x2, int y2, int width, Plot interior, Plot outline) {
        int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
        if (interior != null) {
            for (int y = minY; y <= maxY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    interior.plot(x, y);
                }
            }
        }
        if (outline != null) {
            line(minX, minY, maxX, minY, width, outline);
            line(maxX, minY, maxX, maxY, width, outline);
            line(maxX, maxY, minX, maxY, width, outline);
            line(minX, maxY, minX, minY, width, outline);
        }
    }

    static void ellipse(int x1, int y1, int x2, int y2, int width, Plot interior, Plot outline) {
        double cx = (x1 + x2) / 2.0, cy = (y1 + y2) / 2.0;
        double rx = Math.abs(x2 - x1) / 2.0, ry = Math.abs(y2 - y1) / 2.0;
        if (rx == 0 || ry == 0) {
            line(x1, y1, x2, y2, width, outline != null ? outline : interior);
            return;
        }
        if (interior != null) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                    double dx = (x - cx) / rx, dy = (y - cy) / ry;
                    if (dx * dx + dy * dy <= 1) {
                        interior.plot(x, y);
                    }
                }
            }
        }
        if (outline != null) {
            int steps = (int) Math.max(32, Math.ceil(2 * Math.PI * Math.max(rx, ry)));
            int px = (int) Math.round(cx + rx), py = (int) Math.round(cy);
            for (int i = 1; i <= steps; i++) {
                double t = 2 * Math.PI * i / steps;
                int nx = (int) Math.round(cx + rx * Math.cos(t));
                int ny = (int) Math.round(cy + ry * Math.sin(t));
                line(px, py, nx, ny, width, outline);
                px = nx;
                py = ny;
            }
        }
    }

    private static void stamp(int cx, int cy, int width, Plot p) {
        int r = width / 2;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy <= r * r) {
                    p.plot(cx + dx, cy + dy);
                }
            }
        }
    }
}
