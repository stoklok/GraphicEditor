package ua.kpi.graphedit.format;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

public class JpegFormat implements IImageFormat {
    private final float quality;
    private final int background;

    public JpegFormat() { this(0.9f, 0xFFFFFFFF); }

    public JpegFormat(float quality, int background) {
        if (quality < 0f || quality > 1f) {
            throw new IllegalArgumentException("Якість JPG має бути від 0 до 1");
        }
        this.quality = quality;
        this.background = background;
    }

    @Override public String name() { return "JPG"; }

    @Override public byte[] encode(BufferedImage image) {
        BufferedImage img = ImageUtil.flatten(image, background);
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(out)) {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            writer.setOutput(stream);
            writer.write(null, new IIOImage(img, null, null), param);
            stream.flush();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            writer.dispose();
        }
    }
}
