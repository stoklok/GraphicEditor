package ua.kpi.graphedit.style;

public record DrawCommand(String tool, int x1, int y1, int x2, int y2, DrawStyle style) { }
