package ua.kpi.graphedit.model;

import ua.kpi.graphedit.effects.EffectDecorator;
import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.effects.IRasterImage;
import ua.kpi.graphedit.effects.RasterImage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

public class RasterLayer extends AbstractLayer {
    private RasterImage base;
    private IRasterImage source;
    private final List<String> effectNames = new ArrayList<>();

    public RasterLayer(String name, int width, int height, int fill) {
        super(name);
        this.base = new RasterImage(width, height, fill);
        this.source = base;
    }

    public RasterLayer(String name, RasterImage base) {
        super(name);
        this.base = base;
        this.source = base;
    }

    private RasterLayer(RasterLayer other) {
        super(other);
        this.source = other.source.duplicate();
        this.base = findBase(this.source);
        this.effectNames.addAll(other.effectNames);
    }

    private static RasterImage findBase(IRasterImage s) {
        IRasterImage cur = s;
        while (cur instanceof EffectDecorator d) {
            cur = d.inner();
        }
        return (RasterImage) cur;
    }

    public void applyEffect(String name, UnaryOperator<IRasterImage> effect) {
        source = effect.apply(source);
        effectNames.add(name);
    }

    public void applyEffect(EffectType type) {
        applyEffect(type.name(), type.factory());
    }

    public void restoreEffects(List<String> names) {
        clearEffects();
        for (String code : names) {
            applyEffect(EffectType.valueOf(code));
        }
    }

    public IRasterImage preview(EffectType type) {
        return type.factory().apply(source);
    }

    public IRasterImage current() { return source; }

    public void clearEffects() {
        source = base;
        effectNames.clear();
    }

    public RasterImage base() { return base; }

    public List<String> effects() { return List.copyOf(effectNames); }

    @Override public int width() { return source.width(); }
    @Override public int height() { return source.height(); }
    @Override public int getPixel(int x, int y) { return source.getPixel(x, y); }

    @Override public void setPixel(int x, int y, int argb) {
        base.setPixel(x, y, argb);
    }

    @Override public RasterLayer clone() { return new RasterLayer(this); }
}
