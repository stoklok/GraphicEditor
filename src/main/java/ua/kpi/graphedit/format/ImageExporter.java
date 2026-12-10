package ua.kpi.graphedit.format;

import ua.kpi.graphedit.model.ILayer;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public abstract class ImageExporter {
    protected final IImageFormat format;

    protected ImageExporter(IImageFormat format) {
        this.format = format;
    }

    protected abstract BufferedImage render();

    public boolean containsTransparency() {
        BufferedImage img = render();
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) != 255) {
                    return true;
                }
            }
        }
        return false;
    }

    public byte[] export() {
        return format.encode(render());
    }

    public void exportTo(Path file) throws IOException {
        Files.write(file, export());
    }

    protected static BufferedImage toImage(ILayer layer) {
        BufferedImage img = new BufferedImage(layer.width(), layer.height(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                img.setRGB(x, y, layer.getPixel(x, y));
            }
        }
        return img;
    }
}
