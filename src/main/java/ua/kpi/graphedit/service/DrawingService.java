package ua.kpi.graphedit.service;

import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.LayerLockedException;
import ua.kpi.graphedit.model.LayerProxy;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.IService;
import ua.kpi.graphedit.style.DrawCommand;
import ua.kpi.graphedit.style.DrawStyle;
import ua.kpi.graphedit.style.StyleFactory;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;

public class DrawingService implements IService {
    public static final String PENCIL = "pencil";
    public static final String LINE = "line";
    public static final String RECT = "rect";
    public static final String ELLIPSE = "ellipse";
    public static final String ERASER = "eraser";
    public static final String TEXT = "text";

    private interface Sink {
        void set(int x, int y, int argb);
    }

    private interface Painter {
        void paint(Sink sink);
    }

    private final LayerService layers;
    private final StyleFactory styles;
    private final HistoryManager<DrawAction> history = new HistoryManager<>();

    private int color = 0xFF000000;
    private int lineWidth = 3;
    private boolean fill;
    private String font = "SansSerif";

    public DrawingService(LayerService layers, StyleFactory styles) {
        this.layers = layers;
        this.styles = styles;
    }

    @Override public String name() { return "DrawingService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public void setColor(int argb) { this.color = argb; }

    public void setLineWidth(int width) {
        if (width < 1 || width > 100) {
            throw new IllegalArgumentException("Товщина лінії має бути від 1 до 100");
        }
        this.lineWidth = width;
    }

    public void setFill(boolean fill) { this.fill = fill; }

    public void setFont(String font) {
        if (font == null || font.isBlank()) {
            throw new IllegalArgumentException("Назва шрифту не може бути порожньою");
        }
        this.font = font;
    }

    public DrawStyle style() {
        return styles.getStyle(color, lineWidth, fill, font);
    }

    public boolean draw(String tool, int x1, int y1, int x2, int y2) {
        DrawStyle style = style();
        int m = ShapeRasterizer.margin(style.lineWidth());
        int w = style.lineWidth();
        int c = style.color();
        Painter painter = switch (tool) {
            case LINE -> sink -> ShapeRasterizer.line(x1, y1, x2, y2, w, (x, y) -> sink.set(x, y, c));
            case RECT -> sink -> ShapeRasterizer.rect(x1, y1, x2, y2, w, style.fill(), (x, y) -> sink.set(x, y, c));
            case ELLIPSE -> sink -> ShapeRasterizer.ellipse(x1, y1, x2, y2, w, style.fill(), (x, y) -> sink.set(x, y, c));
            default -> throw new IllegalArgumentException("Невідомий інструмент: " + tool);
        };
        return run(new DrawCommand(tool, x1, y1, x2, y2, style),
                Math.min(x1, x2) - m, Math.min(y1, y2) - m, Math.max(x1, x2) + m, Math.max(y1, y2) + m, painter);
    }

    public boolean stroke(String tool, List<Point> points) {
        if (!PENCIL.equals(tool) && !ERASER.equals(tool)) {
            throw new IllegalArgumentException("Невідомий інструмент: " + tool);
        }
        if (points == null || points.isEmpty()) {
            return false;
        }
        DrawStyle style = ERASER.equals(tool) ? styles.getStyle(0, lineWidth, false, font) : style();
        int m = ShapeRasterizer.margin(style.lineWidth());
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (Point p : points) {
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
        }
        Point first = points.get(0), last = points.get(points.size() - 1);
        int w = style.lineWidth();
        int c = style.color();
        Painter painter = sink -> {
            Point prev = first;
            for (Point p : points) {
                ShapeRasterizer.line(prev.x, prev.y, p.x, p.y, w, (x, y) -> sink.set(x, y, c));
                prev = p;
            }
        };
        return run(new DrawCommand(tool, first.x, first.y, last.x, last.y, style),
                minX - m, minY - m, maxX + m, maxY + m, painter);
    }

    public boolean drawText(String text, int x, int y, int fontSize) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Текст не може бути порожнім");
        }
        if (fontSize < 6 || fontSize > 500) {
            throw new IllegalArgumentException("Розмір шрифту має бути від 6 до 500");
        }
        DrawStyle style = style();
        Font f = new Font(style.font(), Font.PLAIN, fontSize);
        BufferedImage mask = renderText(text, f);
        int textColor = style.color();
        Painter painter = sink -> {
            for (int j = 0; j < mask.getHeight(); j++) {
                for (int i = 0; i < mask.getWidth(); i++) {
                    int coverage = mask.getRGB(i, j) >>> 24;
                    if (coverage > 0) {
                        sink.set(x + i, y + j, withCoverage(textColor, coverage));
                    }
                }
            }
        };
        return run(new DrawCommand(TEXT, x, y, fontSize, 0, style),
                x, y, x + mask.getWidth() - 1, y + mask.getHeight() - 1, painter, true);
    }

    public boolean undo() {
        Optional<DrawAction> action = history.undo();
        action.ifPresent(a -> {
            a.undo();
            layers.notifyChanged();
        });
        return action.isPresent();
    }

    public boolean redo() {
        Optional<DrawAction> action = history.redo();
        action.ifPresent(a -> {
            a.redo();
            layers.notifyChanged();
        });
        return action.isPresent();
    }

    public boolean canUndo() { return history.canUndo(); }
    public boolean canRedo() { return history.canRedo(); }

    public void clearHistory() { history.clear(); }

    private boolean run(DrawCommand cmd, int minX, int minY, int maxX, int maxY, Painter painter) {
        return run(cmd, minX, minY, maxX, maxY, painter, false);
    }

    private boolean run(DrawCommand cmd, int minX, int minY, int maxX, int maxY, Painter painter, boolean blend) {
        RasterLayer raster = target();
        int x0 = Math.max(0, minX), y0 = Math.max(0, minY);
        int x1 = Math.min(raster.width() - 1, maxX), y1 = Math.min(raster.height() - 1, maxY);
        if (x0 > x1 || y0 > y1) {
            return false;
        }
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        int[] before = read(raster, x0, y0, w, h);
        painter.paint((x, y, argb) -> {
            if (x >= x0 && x <= x1 && y >= y0 && y <= y1) {
                raster.setPixel(x, y, blend ? over(argb, raster.base().getPixel(x, y)) : argb);
            }
        });
        int[] after = read(raster, x0, y0, w, h);
        history.push(new DrawAction(cmd, raster, x0, y0, w, h, before, after));
        layers.notifyChanged();
        return true;
    }

    private RasterLayer target() {
        ILayer layer = layers.active();
        if (layer.isLocked()) {
            throw new LayerLockedException(layer.getName());
        }
        if (layer instanceof LayerProxy proxy) {
            return proxy.unwrap();
        }
        if (layer instanceof RasterLayer raster) {
            return raster;
        }
        throw new IllegalStateException("Малювати можна лише на растровому шарі");
    }

    private static int[] read(RasterLayer raster, int x, int y, int w, int h) {
        int[] pixels = new int[w * h];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                pixels[j * w + i] = raster.base().getPixel(x + i, y + j);
            }
        }
        return pixels;
    }

    private static BufferedImage renderText(String text, Font font) {
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = probe.createGraphics();
        FontMetrics fm = g.getFontMetrics(font);
        int w = Math.max(1, fm.stringWidth(text)), h = Math.max(1, fm.getHeight());
        int ascent = fm.getAscent();
        g.dispose();

        BufferedImage mask = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        g = mask.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font);
        g.setColor(java.awt.Color.BLACK);
        g.drawString(text, 0, ascent);
        g.dispose();
        return mask;
    }

    private static int withCoverage(int argb, int coverage) {
        int a = (argb >>> 24) * coverage / 255;
        return (a << 24) | (argb & 0xFFFFFF);
    }

    static int over(int src, int dst) {
        int sa = src >>> 24, da = dst >>> 24;
        int outA = sa + da * (255 - sa) / 255;
        if (outA == 0) {
            return 0;
        }
        int result = outA << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int sc = (src >> shift) & 0xFF, dc = (dst >> shift) & 0xFF;
            int c = (sc * sa + dc * da * (255 - sa) / 255) / outA;
            result |= Math.min(255, c) << shift;
        }
        return result;
    }
}
