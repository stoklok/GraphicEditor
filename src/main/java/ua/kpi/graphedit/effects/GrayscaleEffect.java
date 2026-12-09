package ua.kpi.graphedit.effects;

public class GrayscaleEffect extends EffectDecorator {

    public GrayscaleEffect(IRasterImage inner) {
        super(inner);
    }

    @Override
    protected int transform(int argb) {
        return argb;
    }

    @Override
    protected EffectDecorator wrap(IRasterImage other) {
        return new GrayscaleEffect(other);
    }
}
