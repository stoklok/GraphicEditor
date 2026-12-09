package ua.kpi.graphedit.format;

import ua.kpi.graphedit.model.RasterLayer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ImageImporter {

    public RasterLayer importLayer(Path file, String layerName) throws IOException {
        BufferedImage img;
        try (var in = Files.newInputStream(file)) {
            img = ImageIO.read(in);
        }
        if (img == null) {
            throw new IOException("Не вдалося відкрити файл: невідомий або пошкоджений формат");
        }
        RasterLayer layer = new RasterLayer(layerName, img.getWidth(), img.getHeight(), 0);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                layer.setPixel(x, y, img.getRGB(x, y));
            }
        }
        return layer;
    }
}
