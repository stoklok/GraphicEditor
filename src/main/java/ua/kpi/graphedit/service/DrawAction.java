package ua.kpi.graphedit.service;

import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.style.DrawCommand;

record DrawAction(DrawCommand command, RasterLayer layer, int x, int y, int width, int height,
                  int[] before, int[] after) implements UndoableAction {

    @Override public String code() { return "DRAW"; }

    @Override public String description() {
        return switch (command.tool()) {
            case DrawingService.PENCIL -> "Олівець";
            case DrawingService.ERASER -> "Гумка";
            case DrawingService.LINE -> "Лінія";
            case DrawingService.RECT -> "Прямокутник";
            case DrawingService.ELLIPSE -> "Еліпс";
            case DrawingService.FILL -> "Заливка";
            case DrawingService.TEXT -> "Текст";
            default -> "Малювання";
        } + " на шарі «" + layer.getName() + "»";
    }

    @Override public void undo() {
        write(before);
    }

    @Override public void redo() {
        write(after);
    }

    private void write(int[] pixels) {
        for (int j = 0; j < height; j++) {
            for (int i = 0; i < width; i++) {
                layer.setPixel(x + i, y + j, pixels[j * width + i]);
            }
        }
    }
}
