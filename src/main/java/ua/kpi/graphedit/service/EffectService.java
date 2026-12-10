package ua.kpi.graphedit.service;

import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.effects.IRasterImage;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.LayerLockedException;
import ua.kpi.graphedit.model.LayerProxy;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.IService;

import java.awt.image.BufferedImage;
import java.util.List;

public class EffectService implements IService {
    private final LayerService layers;

    public EffectService(LayerService layers) {
        this.layers = layers;
    }

    @Override public String name() { return "EffectService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public List<EffectType> available() { return List.of(EffectType.values()); }

    public void apply(EffectType type) {
        if (type == null) {
            throw new IllegalArgumentException("Ефект не вибрано");
        }
        RasterLayer raster = requireEditable();
        List<String> before = raster.effects();
        raster.applyEffect(type);
        List<String> after = raster.effects();
        layers.history().record(new SimpleAction("EFFECT",
                "Ефект «" + type.label() + "» на шарі «" + raster.getName() + "»",
                () -> raster.restoreEffects(before), () -> raster.restoreEffects(after)));
        layers.notifyChanged();
    }

    public void clear() {
        RasterLayer raster = requireEditable();
        List<String> before = raster.effects();
        raster.clearEffects();
        if (!before.isEmpty()) {
            layers.history().record(new SimpleAction("EFFECT_CLEAR",
                    "Зняття ефектів із шару «" + raster.getName() + "»",
                    () -> raster.restoreEffects(before), raster::clearEffects));
        }
        layers.notifyChanged();
    }

    public BufferedImage[] preview(EffectType type, int maxSide) {
        if (type == null || maxSide < 1) {
            throw new IllegalArgumentException("Некоректні параметри попереднього перегляду");
        }
        RasterLayer raster = requireEditable();
        IRasterImage after = raster.preview(type);
        int w = raster.width(), h = raster.height();
        int step = Math.max(1, (int) Math.ceil(Math.max(w, h) / (double) maxSide));
        int tw = (w + step - 1) / step, th = (h + step - 1) / step;
        BufferedImage original = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
        BufferedImage result = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                original.setRGB(x, y, raster.getPixel(x * step, y * step));
                result.setRGB(x, y, after.getPixel(x * step, y * step));
            }
        }
        return new BufferedImage[]{original, result};
    }

    public List<String> applied() {
        ILayer layer = layers.active();
        return layer instanceof LayerProxy proxy ? proxy.unwrap().effects()
                : layer instanceof RasterLayer raster ? raster.effects() : List.of();
    }

    private RasterLayer requireEditable() {
        ILayer layer = layers.active();
        if (layer.isLocked()) {
            throw new LayerLockedException(layer.getName());
        }
        if (layer instanceof LayerProxy proxy) {
            return proxy.unwrap();
        }
        if (layer instanceof RasterLayer raster) {
            return raster;
        }
        throw new IllegalStateException("Ефекти можна накладати лише на растровий шар; текстовий шар спершу растеризуйте");
    }
}
