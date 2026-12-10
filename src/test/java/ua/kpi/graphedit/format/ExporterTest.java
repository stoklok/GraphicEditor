package ua.kpi.graphedit.format;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.RasterLayer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExporterTest {

    private static RasterLayer bottom() {
        return new RasterLayer("Нижній", 8, 8, 0xFF3C78C8);
    }

    private static RasterLayer top() {
        RasterLayer layer = new RasterLayer("Верхній", 8, 8, 0x00000000);
        for (int i = 0; i < 8; i++) {
            layer.setPixel(i, i, 0xFFFF0000);
        }
        return layer;
    }

    private static BufferedImage decode(byte[] data) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(data));
    }

    @Test
    void formatsProduceCorrectSignatures() {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        byte[] bmp = new BmpFormat().encode(img);
        byte[] png = new PngFormat().encode(img);
        byte[] jpg = new JpegFormat().encode(img);
        assertEquals(0x42, bmp[0] & 0xFF);
        assertEquals(0x4D, bmp[1] & 0xFF);
        assertEquals(0x89, png[0] & 0xFF);
        assertEquals(0x50, png[1] & 0xFF);
        assertEquals(0xFF, jpg[0] & 0xFF);
        assertEquals(0xD8, jpg[1] & 0xFF);
    }

    @Test
    void everyModeWorksWithEveryFormat() {
        IImageFormat[] formats = {new BmpFormat(), new PngFormat(), new JpegFormat()};
        List<ILayer> stack = List.of(bottom(), top());
        for (IImageFormat format : formats) {
            assertTrue(new FlattenedExporter(stack, 8, 8, format).export().length > 0, format.name());
            assertTrue(new LayerExporter(top(), format).export().length > 0, format.name());
        }
    }

    @Test
    void pngKeepsTransparencyOfSingleLayer() throws IOException {
        BufferedImage img = decode(new LayerExporter(top(), new PngFormat()).export());
        assertEquals(0xFFFF0000, img.getRGB(3, 3));
        assertEquals(0, img.getRGB(0, 5) >>> 24);
    }

    @Test
    void flattenedExportBlendsVisibleLayers() throws IOException {
        BufferedImage img = decode(new FlattenedExporter(List.of(bottom(), top()), 8, 8, new PngFormat()).export());
        assertEquals(0xFFFF0000, img.getRGB(3, 3));
        assertEquals(0xFF3C78C8, img.getRGB(0, 5));
    }

    @Test
    void flattenedExportSkipsInvisibleLayers() throws IOException {
        RasterLayer hidden = top();
        hidden.setVisible(false);
        BufferedImage img = decode(new FlattenedExporter(List.of(bottom(), hidden), 8, 8, new PngFormat()).export());
        assertEquals(0xFF3C78C8, img.getRGB(3, 3));
    }

    @Test
    void jpegAndBmpReplaceTransparencyWithBackground() throws IOException {
        BufferedImage bmp = decode(new LayerExporter(top(), new BmpFormat()).export());
        assertEquals(0xFFFFFFFF, bmp.getRGB(0, 5));
        BufferedImage jpg = decode(new LayerExporter(top(), new JpegFormat()).export());
        assertFalse(jpg.getColorModel().hasAlpha());
    }

    @Test
    void jpegQualityChangesFileSizeAndBackgroundIsUsed() throws IOException {
        BufferedImage noise = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        java.util.Random random = new java.util.Random(1);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                noise.setRGB(x, y, 0xFF000000 | random.nextInt(0xFFFFFF));
            }
        }
        int high = new JpegFormat(1.0f, 0xFFFFFFFF).encode(noise).length;
        int low = new JpegFormat(0.1f, 0xFFFFFFFF).encode(noise).length;
        assertTrue(low < high, "низька якість мала б дати менший файл");
        assertThrows(IllegalArgumentException.class, () -> new JpegFormat(1.5f, 0));

        BufferedImage transparent = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        BufferedImage jpg = decode(new JpegFormat(1.0f, 0xFFFF0000).encode(transparent));
        assertTrue(((jpg.getRGB(4, 4) >> 16) & 0xFF) > 200);
        assertTrue((jpg.getRGB(4, 4) & 0xFF) < 60);
        BufferedImage bmp = decode(new BmpFormat(0xFF00FF00).encode(transparent));
        assertEquals(0xFF00FF00, bmp.getRGB(4, 4));
    }
}
