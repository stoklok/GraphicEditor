package ua.kpi.graphedit.service;

import ua.kpi.graphedit.format.BmpFormat;
import ua.kpi.graphedit.format.FlattenedExporter;
import ua.kpi.graphedit.format.IImageFormat;
import ua.kpi.graphedit.format.ImageImporter;
import ua.kpi.graphedit.format.JpegFormat;
import ua.kpi.graphedit.format.LayerExporter;
import ua.kpi.graphedit.format.PngFormat;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.IService;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public class FileService implements IService {
    private final ProjectService projects;
    private final LayerService layers;
    private final EventBus bus;
    private final ImageImporter importer = new ImageImporter();

    public FileService(ProjectService projects, LayerService layers, EventBus bus) {
        this.projects = projects;
        this.layers = layers;
        this.bus = bus;
    }

    @Override public String name() { return "FileService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public static List<String> formatNames() { return List.of("PNG", "JPG", "BMP"); }

    public static IImageFormat formatByName(String name) {
        if (name != null) {
            switch (name.toUpperCase(Locale.ROOT)) {
                case "PNG": return new PngFormat();
                case "JPG":
                case "JPEG": return new JpegFormat();
                case "BMP": return new BmpFormat();
                default: break;
            }
        }
        throw new IllegalArgumentException("Непідтримуваний формат: " + name);
    }

    public IImageFormat exportFormat(String name, int jpegQualityPercent) {
        int background = 0xFF000000 | ProjectService.parseColor(projects.requireCurrent().getBackground());
        IImageFormat format = formatByName(name);
        return switch (format.name()) {
            case "JPG" -> new JpegFormat(Math.max(0, Math.min(100, jpegQualityPercent)) / 100f, background);
            case "BMP" -> new BmpFormat(background);
            default -> format;
        };
    }

    public boolean exportHasTransparency(boolean layerOnly, int layerIndex) {
        Project p = projects.requireCurrent();
        IImageFormat none = new PngFormat();
        if (layerOnly) {
            List<ILayer> all = layers.layers();
            if (layerIndex < 0 || layerIndex >= all.size()) {
                throw new IllegalArgumentException("Немає шару з номером " + layerIndex);
            }
            return new LayerExporter(all.get(layerIndex), none).containsTransparency();
        }
        return new FlattenedExporter(p.getLayers(), p.getWidth(), p.getHeight(), none).containsTransparency();
    }

    public static IImageFormat formatFor(Path file) {
        String fileName = file.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) {
            throw new IllegalArgumentException("У файлі немає розширення: " + fileName);
        }
        return formatByName(fileName.substring(dot + 1));
    }

    public void exportProject(Path file) throws IOException {
        exportProject(file, formatFor(file));
    }

    public void exportProject(Path file, IImageFormat format) throws IOException {
        Project p = projects.requireCurrent();
        new FlattenedExporter(p.getLayers(), p.getWidth(), p.getHeight(), format).exportTo(file);
        bus.publish("file.exported", file.toString());
    }

    public void exportLayer(Path file, int index, IImageFormat format) throws IOException {
        List<ILayer> all = layers.layers();
        if (index < 0 || index >= all.size()) {
            throw new IllegalArgumentException("Немає шару з номером " + index);
        }
        new LayerExporter(all.get(index), format).exportTo(file);
        bus.publish("file.exported", file.toString());
    }

    public RasterLayer readImage(Path file) throws IOException {
        return importer.importLayer(file, baseName(file));
    }

    public ILayer addImportedLayer(RasterLayer layer) {
        return layers.addLayer(layer);
    }

    public Project createProjectFromImage(RasterLayer image) {
        Project project = projects.createProject(image.getName(), image.width(), image.height(), "#FFFFFF");
        layers.addLayer(image);
        layers.remove(0);
        return project;
    }

    public ILayer importAsLayer(Path file) throws IOException {
        return addImportedLayer(readImage(file));
    }

    public Project importAsProject(Path file) throws IOException {
        return createProjectFromImage(readImage(file));
    }

    private static String baseName(Path file) {
        String fileName = file.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
