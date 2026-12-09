package ua.kpi.graphedit.effects;

public class BlurEffect extends EffectDecorator {

    public BlurEffect(IRasterImage inner) {
        super(inner);
    }

    @Override
    protected int transform(int argb) {
        return argb;
    }

    @Override
    protected EffectDecorator wrap(IRasterImage other) {
        return new BlurEffect(other);
    }
}
