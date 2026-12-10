package ua.kpi.graphedit.effects;

public abstract class EffectDecorator implements IRasterImage {
    protected final IRasterImage inner;

    protected EffectDecorator(IRasterImage inner) {
        this.inner = inner;
    }

    protected abstract int transform(int argb);

    public IRasterImage inner() { return inner; }

    protected abstract EffectDecorator wrap(IRasterImage other);

    @Override public int width() { return inner.width(); }
    @Override public int height() { return inner.height(); }
    @Override public long version() { return inner.version(); }

    @Override public int getPixel(int x, int y) {
        return transform(inner.getPixel(x, y));
    }

    @Override public IRasterImage duplicate() {
        return wrap(inner.duplicate());
    }

    protected static int a(int c) { return c >>> 24; }
    protected static int r(int c) { return (c >> 16) & 0xFF; }
    protected static int g(int c) { return (c >> 8) & 0xFF; }
    protected static int b(int c) { return c & 0xFF; }

    protected static int argb(int a, int r, int g, int b) {
        return (a << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
}
