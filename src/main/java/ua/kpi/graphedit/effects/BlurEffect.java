package ua.kpi.graphedit.effects;

public class BlurEffect extends EffectDecorator {
    public BlurEffect(IRasterImage inner) { super(inner); }

    @Override protected int transform(int c) { return c; }

    @Override public int getPixel(int x, int y) {
        long a = 0, r = 0, g = 0, b = 0;
        int n = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int xx = x + dx, yy = y + dy;
                if (xx < 0 || yy < 0 || xx >= width() || yy >= height()) continue;
                int c = inner.getPixel(xx, yy);
                a += a(c); r += r(c); g += g(c); b += b(c);
                n++;
            }
        }
        return argb((int) (a / n), (int) (r / n), (int) (g / n), (int) (b / n));
    }

    @Override protected EffectDecorator wrap(IRasterImage other) { return new BlurEffect(other); }
}
