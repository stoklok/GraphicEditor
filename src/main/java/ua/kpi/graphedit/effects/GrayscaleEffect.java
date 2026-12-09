package ua.kpi.graphedit.effects;

public class GrayscaleEffect extends EffectDecorator {
    public GrayscaleEffect(IRasterImage inner) { super(inner); }

    @Override protected int transform(int c) {
        int y = (int) Math.round(0.299 * r(c) + 0.587 * g(c) + 0.114 * b(c));
        return argb(a(c), y, y, y);
    }

    @Override protected EffectDecorator wrap(IRasterImage other) { return new GrayscaleEffect(other); }
}
