package ua.kpi.graphedit.model;

public class LayerProxy implements ILayer {

    private static UnsupportedOperationException notReady() {
        return new UnsupportedOperationException("LayerProxy ще не реалізовано");
    }

    @Override public String getName() { throw notReady(); }
    @Override public void setName(String name) { throw notReady(); }
    @Override public int width() { throw notReady(); }
    @Override public int height() { throw notReady(); }
    @Override public int getPixel(int x, int y) { throw notReady(); }
    @Override public void setPixel(int x, int y, int argb) { throw notReady(); }
    @Override public boolean isLocked() { throw notReady(); }
    @Override public void setLocked(boolean locked) { throw notReady(); }
    @Override public boolean isVisible() { throw notReady(); }
    @Override public int getOpacity() { throw notReady(); }
    @Override public ILayer clone() { throw notReady(); }
}
