package ua.kpi.graphedit.effects;

public class NegativeEffect extends EffectDecorator {
    public NegativeEffect(IRasterImage inner) { super(inner); }

    @Override protected int transform(int c) {
        return argb(a(c), 255 - r(c), 255 - g(c), 255 - b(c));
    }

    @Override protected EffectDecorator wrap(IRasterImage other) { return new NegativeEffect(other); }
}
