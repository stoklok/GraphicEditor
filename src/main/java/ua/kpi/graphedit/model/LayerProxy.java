package ua.kpi.graphedit.model;

import ua.kpi.graphedit.service.StorageService;

public class LayerProxy implements ILayer {
    private final int id;
    private final String initialName;
    private final StorageService storage;
    private RasterLayer real;
    private boolean locked;

    public LayerProxy(int id, String name, StorageService storage) {
        this.id = id;
        this.initialName = name;
        this.storage = storage;
    }

    private RasterLayer real() {
        if (real == null) {
            real = storage.loadLayer(id, initialName);
            real.setLocked(locked);
        }
        return real;
    }

    public boolean isLoaded() { return real != null; }

    @Override public String getName() { return real == null ? initialName : real.getName(); }
    @Override public void setName(String name) { real().setName(name); }
    @Override public int width() { return real().width(); }
    @Override public int height() { return real().height(); }
    @Override public int getPixel(int x, int y) { return real().getPixel(x, y); }

    @Override public void setPixel(int x, int y, int argb) {
        if (locked) {
            throw new LayerLockedException(getName());
        }
        real().setPixel(x, y, argb);
    }

    @Override public boolean isLocked() { return locked; }
    @Override public void setLocked(boolean locked) {
        this.locked = locked;
        if (real != null) real.setLocked(locked);
    }
    @Override public boolean isVisible() { return real().isVisible(); }
    @Override public int getOpacity() { return real().getOpacity(); }

    @Override public ILayer clone() { return real().clone(); }

    public RasterLayer unwrap() { return real(); }
}
