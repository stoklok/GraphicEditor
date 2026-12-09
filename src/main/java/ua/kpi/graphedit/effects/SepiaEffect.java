package ua.kpi.graphedit.effects;

public class SepiaEffect extends EffectDecorator {
    public SepiaEffect(IRasterImage inner) { super(inner); }

    @Override protected int transform(int c) {
        int R = (int) (0.393 * r(c) + 0.769 * g(c) + 0.189 * b(c));
        int G = (int) (0.349 * r(c) + 0.686 * g(c) + 0.168 * b(c));
        int B = (int) (0.272 * r(c) + 0.534 * g(c) + 0.131 * b(c));
        return argb(a(c), R, G, B);
    }

    @Override protected EffectDecorator wrap(IRasterImage other) { return new SepiaEffect(other); }
}
