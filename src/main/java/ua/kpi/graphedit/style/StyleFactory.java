package ua.kpi.graphedit.style;

import java.util.HashMap;
import java.util.Map;

public class StyleFactory {
    private final Map<DrawStyle, DrawStyle> cache = new HashMap<>();

    public DrawStyle getStyle(int color, int lineWidth, boolean fill, String font) {
        return cache.computeIfAbsent(new DrawStyle(color, lineWidth, fill, font), s -> s);
    }

    public DrawStyle getStyle(int color, int lineWidth, FillMode mode, String font, int fillColor) {
        return cache.computeIfAbsent(new DrawStyle(color, lineWidth, mode, font, fillColor), s -> s);
    }

    public int size() { return cache.size(); }
}
