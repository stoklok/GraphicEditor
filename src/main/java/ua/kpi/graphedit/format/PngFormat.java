package ua.kpi.graphedit.format;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

public class PngFormat implements IImageFormat {
    @Override public String name() { return "PNG"; }

    @Override public byte[] encode(BufferedImage image) {
        BufferedImage img = image;
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (!ImageIO.write(img, "png", out)) {
                throw new IOException("Немає кодувальника для формату PNG");
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
