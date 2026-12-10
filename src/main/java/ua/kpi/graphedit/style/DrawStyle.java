package ua.kpi.graphedit.style;

public record DrawStyle(int color, int lineWidth, FillMode fillMode, String font, int fillColor) {

    public DrawStyle(int color, int lineWidth, boolean fill, String font) {
        this(color, lineWidth, fill ? FillMode.BOTH : FillMode.OUTLINE, font, color);
    }

    public boolean fill() { return fillMode != FillMode.OUTLINE; }

    public boolean outline() { return fillMode != FillMode.FILL; }
}
