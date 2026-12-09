package ua.kpi.graphedit.model;

public abstract class AbstractLayer implements ILayer {
    protected String name;
    protected boolean locked;
    protected boolean visible = true;
    protected int opacity = 100;

    protected AbstractLayer(String name) {
        this.name = name;
    }

    protected AbstractLayer(AbstractLayer other) {
        this.name = other.name + " (копія)";
        this.locked = false;
        this.visible = other.visible;
        this.opacity = other.opacity;
    }

    @Override public abstract ILayer clone();

    @Override public String getName() { return name; }
    @Override public void setName(String name) { this.name = name; }
    @Override public boolean isLocked() { return locked; }
    @Override public void setLocked(boolean locked) { this.locked = locked; }
    @Override public boolean isVisible() { return visible; }
    @Override public void setVisible(boolean visible) { this.visible = visible; }
    @Override public int getOpacity() { return opacity; }
    @Override public void setOpacity(int opacity) { this.opacity = opacity; }
}
