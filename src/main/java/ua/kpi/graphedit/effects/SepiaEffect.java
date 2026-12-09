package ua.kpi.graphedit.effects;

public class SepiaEffect extends EffectDecorator {

    public SepiaEffect(IRasterImage inner) {
        super(inner);
    }

    @Override
    protected int transform(int argb) {
        return argb;
    }

    @Override
    protected EffectDecorator wrap(IRasterImage other) {
        return new SepiaEffect(other);
    }
}
