package ua.kpi.graphedit.effects;

public class NegativeEffect extends EffectDecorator {

    public NegativeEffect(IRasterImage inner) {
        super(inner);
    }

    @Override
    protected int transform(int argb) {
        return argb;
    }

    @Override
    protected EffectDecorator wrap(IRasterImage other) {
        return new NegativeEffect(other);
    }
}
