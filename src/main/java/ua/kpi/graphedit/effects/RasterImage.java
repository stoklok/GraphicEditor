package ua.kpi.graphedit.effects;

import java.util.Arrays;

public class RasterImage implements IRasterImage {
    private final int width;
    private final int height;
    private final int[] pixels;
    private long version;

    public RasterImage(int width, int height, int fill) {
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
        Arrays.fill(pixels, fill);
    }

    private RasterImage(int width, int height, int[] pixels) {
        this.width = width;
        this.height = height;
        this.pixels = pixels;
    }

    public static RasterImage of(int width, int height, int[] pixels) {
        if (pixels.length != width * height) {
            throw new IllegalArgumentException("Розмір масиву не відповідає розмірам зображення");
        }
        return new RasterImage(width, height, pixels.clone());
    }

    public int[] toArray() {
        return pixels.clone();
    }

    @Override public int width() { return width; }
    @Override public int height() { return height; }

    @Override public int getPixel(int x, int y) {
        return pixels[y * width + x];
    }

    @Override public long version() { return version; }

    public void setPixel(int x, int y, int argb) {
        pixels[y * width + x] = argb;
        version++;
    }

    @Override public IRasterImage duplicate() {
        return new RasterImage(width, height, pixels.clone());
    }
}
