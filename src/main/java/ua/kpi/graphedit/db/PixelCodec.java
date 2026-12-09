package ua.kpi.graphedit.db;

import ua.kpi.graphedit.effects.RasterImage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

final class PixelCodec {
    private PixelCodec() { }

    static byte[] encode(RasterImage image) {
        int w = image.width(), h = image.height();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, w, h, image.toArray(), 0, w);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static RasterImage decode(byte[] data, int w, int h) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
            return RasterImage.of(w, h, img.getRGB(0, 0, w, h, null, 0, w));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
