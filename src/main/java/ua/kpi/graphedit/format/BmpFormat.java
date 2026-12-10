package ua.kpi.graphedit.format;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

public class BmpFormat implements IImageFormat {
    private final int background;

    public BmpFormat() { this(0xFFFFFFFF); }

    public BmpFormat(int background) { this.background = background; }

    @Override public String name() { return "BMP"; }

    @Override public byte[] encode(BufferedImage image) {
        BufferedImage img = ImageUtil.flatten(image, background);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (!ImageIO.write(img, "bmp", out)) {
                throw new IOException("Немає кодувальника для формату BMP");
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
