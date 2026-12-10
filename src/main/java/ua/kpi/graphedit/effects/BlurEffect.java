package ua.kpi.graphedit.effects;

public class BlurEffect extends EffectDecorator {
    private int[] cache;
    private long cachedVersion = -1;

    public BlurEffect(IRasterImage inner) { super(inner); }

    @Override protected int transform(int c) { return c; }

    @Override public int getPixel(int x, int y) {
        long v = inner.version();
        if (cache == null || cachedVersion != v) {
            rebuild();
            cachedVersion = v;
        }
        return cache[y * width() + x];
    }

    private void rebuild() {
        int w = width(), h = height();
        int[] src = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                src[y * w + x] = inner.getPixel(x, y);
            }
        }
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                long a = 0, r = 0, g = 0, b = 0;
                int n = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int xx = x + dx, yy = y + dy;
                        if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
                        int c = src[yy * w + xx];
                        a += a(c); r += r(c); g += g(c); b += b(c);
                        n++;
                    }
                }
                out[y * w + x] = argb((int) (a / n), (int) (r / n), (int) (g / n), (int) (b / n));
            }
        }
        cache = out;
    }

    @Override protected EffectDecorator wrap(IRasterImage other) { return new BlurEffect(other); }
}
