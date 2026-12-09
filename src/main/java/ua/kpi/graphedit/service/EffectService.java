package ua.kpi.graphedit.service;

import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.LayerLockedException;
import ua.kpi.graphedit.model.LayerProxy;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.IService;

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
        requireEditable().applyEffect(type);
        layers.notifyChanged();
    }

    public void clear() {
        requireEditable().clearEffects();
        layers.notifyChanged();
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
        throw new IllegalStateException("Ефекти можна накладати лише на растровий шар");
    }
}
