package ua.kpi.graphedit.format;

import ua.kpi.graphedit.model.ILayer;

import java.awt.image.BufferedImage;

public class LayerExporter extends ImageExporter {
    private final ILayer layer;

    public LayerExporter(ILayer layer, IImageFormat format) {
        super(format);
        this.layer = layer;
    }

    @Override protected BufferedImage render() { return toImage(layer); }
}
