package ua.kpi.graphedit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.soa.EventBus;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileServiceTest {

    private ProjectService projects;
    private LayerService layers;
    private FileService files;
    private Path dir;
    private List<Object> exported;

    @BeforeEach
    void setUp() throws IOException {
        EventBus bus = new EventBus();
        projects = new ProjectService(new StorageService(null, bus), bus);
        layers = new LayerService(projects, bus);
        files = new FileService(projects, layers, bus);
        projects.createProject("P", 6, 4, "#3C78C8");
        dir = Files.createTempDirectory("graphedit-test");
        exported = new ArrayList<>();
        bus.subscribe("file.exported", exported::add);
    }

    @Test
    void exportsPngWithExactPixels() throws IOException {
        layers.layers().get(0).setPixel(2, 1, 0xFFFF0000);
        Path file = dir.resolve("out.png");
        files.exportProject(file);
        BufferedImage img = ImageIO.read(file.toFile());
        assertEquals(6, img.getWidth());
        assertEquals(4, img.getHeight());
        assertEquals(0xFFFF0000, img.getRGB(2, 1));
        assertEquals(0xFF3C78C8, img.getRGB(0, 0));
        assertEquals(List.of(file.toString()), exported);
    }

    @Test
    void exportsBmpAndJpg() throws IOException {
        Path bmp = dir.resolve("out.bmp");
        Path jpg = dir.resolve("out.JPG");
        files.exportProject(bmp);
        files.exportProject(jpg);
        assertNotNull(ImageIO.read(bmp.toFile()));
        assertNotNull(ImageIO.read(jpg.toFile()));
    }

    @Test
    void hiddenLayerIsNotExported() throws IOException {
        layers.addRaster("Верх").setPixel(0, 0, 0xFFFF0000);
        layers.setVisible(1, false);
        Path file = dir.resolve("hidden.png");
        files.exportProject(file);
        assertEquals(0xFF3C78C8, ImageIO.read(file.toFile()).getRGB(0, 0));
    }

    @Test
    void exportsSingleLayer() throws IOException {
        Path file = dir.resolve("layer.png");
        files.exportLayer(file, 0, FileService.formatByName("png"));
        assertEquals(0xFF3C78C8, ImageIO.read(file.toFile()).getRGB(5, 3));
        assertThrows(IllegalArgumentException.class,
                () -> files.exportLayer(dir.resolve("x.png"), 3, FileService.formatByName("png")));
    }

    @Test
    void unknownExtensionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> files.exportProject(dir.resolve("out.gif")));
        assertThrows(IllegalArgumentException.class, () -> files.exportProject(dir.resolve("noext")));
        assertThrows(IllegalArgumentException.class, () -> FileService.formatByName(null));
    }

    @Test
    void formatLookupIsCaseInsensitive() {
        assertEquals("JPG", FileService.formatByName("jpeg").name());
        assertEquals("BMP", FileService.formatByName("Bmp").name());
        assertEquals(List.of("PNG", "JPG", "BMP"), FileService.formatNames());
    }

    @Test
    void importedImageBecomesNewLayer() throws IOException {
        Path file = dir.resolve("pic.png");
        files.exportProject(file);
        ILayer layer = files.importAsLayer(file);
        assertEquals("pic", layer.getName());
        assertEquals(2, layers.layers().size());
        assertSame(layer, layers.active());
        assertEquals(0xFF3C78C8, layer.getPixel(0, 0));
    }

    @Test
    void readingImageDoesNotTouchProject() throws IOException {
        Path file = dir.resolve("only-read.png");
        files.exportProject(file);
        var layer = files.readImage(file);
        assertEquals("only-read", layer.getName());
        assertEquals(1, layers.layers().size());
        files.addImportedLayer(layer);
        assertEquals(2, layers.layers().size());
    }

    @Test
    void importAsProjectUsesImageSize() throws IOException {
        Path file = dir.resolve("photo.png");
        files.exportProject(file);
        Project p = files.importAsProject(file);
        assertEquals("photo", p.getName());
        assertEquals(6, p.getWidth());
        assertEquals(4, p.getHeight());
        assertEquals(1, p.getLayers().size());
        assertEquals(0xFF3C78C8, p.getLayers().get(0).getPixel(2, 2));
    }

    @Test
    void brokenFileIsReportedAndProjectKept() throws IOException {
        Path file = dir.resolve("bad.png");
        Files.writeString(file, "це не зображення");
        assertThrows(IOException.class, () -> files.importAsLayer(file));
        assertEquals(1, layers.layers().size());
    }

    @Test
    void exportFormatUsesProjectBackgroundAndQuality() throws IOException {
        layers.layers().get(0).setOpacity(100);
        layers.addRaster("Прозорий");
        layers.setVisible(0, false);
        Path file = dir.resolve("bg.bmp");
        files.exportProject(file, files.exportFormat("BMP", 90));
        BufferedImage img = ImageIO.read(file.toFile());
        assertEquals(0x3C78C8, img.getRGB(2, 2) & 0xFFFFFF);
        assertEquals("JPG", files.exportFormat("jpg", 50).name());
        assertEquals("PNG", files.exportFormat("png", 50).name());
    }

    @Test
    void detectsTransparencyBeforeExport() {
        assertFalse(files.exportHasTransparency(false, 0));
        layers.addRaster("Прозорий");
        assertFalse(files.exportHasTransparency(false, 0));
        layers.setVisible(0, false);
        assertTrue(files.exportHasTransparency(false, 0));
        assertTrue(files.exportHasTransparency(true, 1));
        assertFalse(files.exportHasTransparency(true, 0));
        assertThrows(IllegalArgumentException.class, () -> files.exportHasTransparency(true, 9));
    }
}
