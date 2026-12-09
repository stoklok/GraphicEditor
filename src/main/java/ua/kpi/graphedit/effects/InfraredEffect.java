package ua.kpi.graphedit.effects;

public class InfraredEffect extends EffectDecorator {
    public InfraredEffect(IRasterImage inner) { super(inner); }

    @Override protected int transform(int c) {
        return argb(a(c), g(c), r(c), b(c));
    }

    @Override protected EffectDecorator wrap(IRasterImage other) { return new InfraredEffect(other); }
}
