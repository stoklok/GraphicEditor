package ua.kpi.graphedit.model;

import ua.kpi.graphedit.service.StorageService;

public class LayerProxy implements ILayer {
    private final long id;
    private final StorageService storage;
    private RasterLayer real;
    private String name;
    private boolean locked;
    private boolean visible = true;
    private int opacity = 100;

    public LayerProxy(long id, String name, StorageService storage) {
        this.id = id;
        this.name = name;
        this.storage = storage;
    }

    private RasterLayer real() {
        if (real == null) {
            real = storage.loadLayer(id);
            real.setName(name);
            real.setLocked(locked);
            real.setVisible(visible);
            real.setOpacity(opacity);
        }
        return real;
    }

    public long id() { return id; }

    public boolean isLoaded() { return real != null; }

    public RasterLayer unwrap() { return real(); }

    @Override public String getName() { return name; }

    @Override public void setName(String name) {
        this.name = name;
        if (real != null) real.setName(name);
    }

    @Override public int width() { return real().width(); }
    @Override public int height() { return real().height(); }
    @Override public int getPixel(int x, int y) { return real().getPixel(x, y); }

    @Override public void setPixel(int x, int y, int argb) {
        if (locked) {
            throw new LayerLockedException(name);
        }
        real().setPixel(x, y, argb);
    }

    @Override public boolean isLocked() { return locked; }

    @Override public void setLocked(boolean locked) {
        this.locked = locked;
        if (real != null) real.setLocked(locked);
    }

    @Override public boolean isVisible() { return visible; }

    @Override public void setVisible(boolean visible) {
        this.visible = visible;
        if (real != null) real.setVisible(visible);
    }

    @Override public int getOpacity() { return opacity; }

    @Override public void setOpacity(int opacity) {
        this.opacity = opacity;
        if (real != null) real.setOpacity(opacity);
    }

    @Override public ILayer clone() { return real().clone(); }
}
