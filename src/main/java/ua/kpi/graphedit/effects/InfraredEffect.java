package ua.kpi.graphedit.effects;

public class InfraredEffect extends EffectDecorator {

    public InfraredEffect(IRasterImage inner) {
        super(inner);
    }

    @Override
    protected int transform(int argb) {
        return argb;
    }

    @Override
    protected EffectDecorator wrap(IRasterImage other) {
        return new InfraredEffect(other);
    }
}
