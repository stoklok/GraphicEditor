package ua.kpi.graphedit.format;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

public class JpegFormat implements IImageFormat {
    @Override public String name() { return "JPG"; }

    @Override public byte[] encode(BufferedImage image) {
        BufferedImage img = ImageUtil.flatten(image, 0xFFFFFFFF);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (!ImageIO.write(img, "jpg", out)) {
                throw new IOException("Немає кодувальника для формату JPG");
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
