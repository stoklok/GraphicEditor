package ua.kpi.graphedit.format;

import ua.kpi.graphedit.model.ILayer;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

public class FlattenedExporter extends ImageExporter {
    private final List<ILayer> layers;
    private final int width, height;

    public FlattenedExporter(List<ILayer> layers, int width, int height, IImageFormat format) {
        super(format);
        this.layers = layers;
        this.width = width;
        this.height = height;
    }

    @Override protected BufferedImage render() {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        for (ILayer l : layers) {
            if (!l.isVisible()) continue;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, l.getOpacity() / 100f));
            g.drawImage(toImage(l), 0, 0, null);
        }
        g.dispose();
        return out;
    }
}
