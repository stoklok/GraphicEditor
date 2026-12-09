package ua.kpi.graphedit.service;

import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.style.DrawCommand;

record DrawAction(DrawCommand command, RasterLayer layer, int x, int y, int width, int height,
                  int[] before, int[] after) {

    void undo() {
        write(before);
    }

    void redo() {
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
