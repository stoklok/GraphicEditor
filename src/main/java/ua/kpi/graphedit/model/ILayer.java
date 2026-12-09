package ua.kpi.graphedit.model;

public interface ILayer extends Cloneable {
    String getName();
    void setName(String name);
    int width();
    int height();
    int getPixel(int x, int y);
    void setPixel(int x, int y, int argb);
    boolean isLocked();
    void setLocked(boolean locked);
    boolean isVisible();
    int getOpacity();
    ILayer clone();
}
