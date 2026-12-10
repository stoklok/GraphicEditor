package ua.kpi.graphedit.service;

import ua.kpi.graphedit.db.ProjectRepository.ProjectInfo;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.IService;

import java.util.List;
import java.util.Optional;

public class ProjectService implements IService {
    private final StorageService storage;
    private final EventBus bus;
    private volatile Project current;

    public ProjectService(StorageService storage, EventBus bus) {
        this.storage = storage;
        this.bus = bus;
    }

    @Override public String name() { return "ProjectService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public Project createProject(String name, int width, int height, String background) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Назва проєкту не може бути порожньою");
        }
        int argb = parseColor(background);
        Project project = new Project(name.trim(), width, height, background);
        project.addLayer(new RasterLayer("Фон", width, height, argb));
        current = project;
        bus.publish("project.opened", project.getName());
        return project;
    }

    public Optional<Project> open(long id) {
        Optional<Project> opened = storage.openProject(id);
        opened.ifPresent(p -> {
            current = p;
            bus.publish("project.opened", p.getName());
        });
        return opened;
    }

    public long save() {
        return storage.saveProject(requireCurrent());
    }

    public void close() {
        if (current != null) {
            String name = current.getName();
            current = null;
            bus.publish("project.closed", name);
        }
    }

    public boolean hasCurrent() { return current != null; }

    public Project requireCurrent() {
        if (current == null) {
            throw new IllegalStateException("Немає відкритого проєкту");
        }
        return current;
    }

    public List<ProjectInfo> list() { return storage.listProjects(); }

    public void delete(long id) {
        if (current != null && current.getId() == id) {
            close();
        }
        storage.deleteProject(id);
    }

    public static int parseColor(String hex) {
        if (hex == null || !hex.matches("#[0-9A-Fa-f]{6}")) {
            throw new IllegalArgumentException("Колір має бути у форматі #RRGGBB");
        }
        return 0xFF000000 | Integer.parseInt(hex.substring(1), 16);
    }
}
