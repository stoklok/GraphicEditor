package ua.kpi.graphedit.effects;

public interface IRasterImage {
    int width();
    int height();
    int getPixel(int x, int y);
    IRasterImage duplicate();
}
