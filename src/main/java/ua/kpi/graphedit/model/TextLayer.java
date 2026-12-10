package ua.kpi.graphedit.model;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class TextLayer extends AbstractLayer {
    private final int width, height;
    private TextSpec spec;
    private BufferedImage mask;

    public TextLayer(String name, int width, int height, String text) {
        this(name, width, height, TextSpec.of(text));
    }

    public TextLayer(String name, int width, int height, TextSpec spec) {
        super(name);
        this.width = width;
        this.height = height;
        this.spec = spec;
    }

    private TextLayer(TextLayer other) {
        super(other);
        this.width = other.width;
        this.height = other.height;
        this.spec = other.spec;
    }

    public String getText() { return spec.text(); }

    public TextSpec spec() { return spec; }

    public synchronized void setSpec(TextSpec value) {
        this.spec = value;
        this.mask = null;
    }

    @Override public int width() { return width; }
    @Override public int height() { return height; }

    @Override public synchronized int getPixel(int x, int y) {
        BufferedImage m = mask();
        int lx = x - spec.x(), ly = y - spec.y();
        if (lx < 0 || ly < 0 || lx >= m.getWidth() || ly >= m.getHeight()) {
            return 0;
        }
        return m.getRGB(lx, ly);
    }

    @Override public void setPixel(int x, int y, int argb) {
        throw new UnsupportedOperationException("Текстовий шар не є растровим: спершу растеризуйте його");
    }

    public synchronized boolean contains(int x, int y) {
        BufferedImage m = mask();
        return x >= spec.x() && y >= spec.y() && x < spec.x() + m.getWidth() && y < spec.y() + m.getHeight();
    }

    private BufferedImage mask() {
        if (mask == null) {
            mask = render(spec);
        }
        return mask;
    }

    static BufferedImage render(TextSpec s) {
        int style = (s.bold() ? Font.BOLD : 0) | (s.italic() ? Font.ITALIC : 0);
        Font font = new Font(s.fontName(), style, s.size());
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = probe.createGraphics();
        FontMetrics fm = g.getFontMetrics(font);
        String[] lines = s.text().split("\n", -1);
        int w = 1;
        for (String line : lines) {
            w = Math.max(w, fm.stringWidth(line));
        }
        int lineHeight = fm.getHeight();
        int h = Math.max(1, lineHeight * lines.length);
        int ascent = fm.getAscent();
        g.dispose();

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font);
        g.setColor(new Color(s.color(), true));
        for (int i = 0; i < lines.length; i++) {
            g.drawString(lines[i], 0, ascent + i * lineHeight);
        }
        g.dispose();
        return img;
    }

    public RasterLayer toRaster() {
        RasterLayer raster = new RasterLayer(getName(), width, height, 0);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = getPixel(x, y);
                if (argb != 0) {
                    raster.setPixel(x, y, argb);
                }
            }
        }
        raster.setVisible(visible);
        raster.setOpacity(opacity);
        raster.setLocked(locked);
        return raster;
    }

    @Override public TextLayer clone() { return new TextLayer(this); }
}
