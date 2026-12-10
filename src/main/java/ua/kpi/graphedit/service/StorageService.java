package ua.kpi.graphedit.service;

import ua.kpi.graphedit.db.DataAccessException;
import ua.kpi.graphedit.db.DatabaseContext;
import ua.kpi.graphedit.db.HistoryRepository;
import ua.kpi.graphedit.db.LayerRepository;
import ua.kpi.graphedit.db.LayerRepository.LayerRecord;
import ua.kpi.graphedit.db.ProjectRepository;
import ua.kpi.graphedit.db.ProjectRepository.ProjectInfo;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.LayerProxy;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.IService;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class StorageService implements IService {
    private final DatabaseContext db;
    private final EventBus bus;
    private final ProjectRepository projects;
    private final LayerRepository layers;
    private final HistoryRepository journal;
    private int loadCount;

    public StorageService(DatabaseContext db, EventBus bus) {
        this.db = db;
        this.bus = bus;
        this.projects = new ProjectRepository(db);
        this.layers = new LayerRepository(db);
        this.journal = new HistoryRepository(db);
    }

    @Override public String name() { return "StorageService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public long saveProject(Project project) {
        for (ILayer layer : project.getLayers()) {
            if (layer instanceof LayerProxy proxy) {
                proxy.unwrap();
            }
        }
        boolean isNew = project.getId() == 0;
        if (isNew && projects.findByName(project.getName()).isPresent()) {
            throw new IllegalArgumentException("Проєкт з назвою «" + project.getName() + "» уже існує");
        }
        try {
            db.inTransaction(c -> {
                if (isNew) {
                    projects.insert(project);
                } else {
                    projects.touch(project.getId());
                    layers.deleteByProject(project.getId());
                }
                int position = 0;
                for (ILayer layer : project.getLayers()) {
                    layers.insert(project.getId(), position++, layer);
                }
                journal.replace(project.getId(), project.getJournal());
            });
        } catch (SQLException e) {
            if (isNew) project.setId(0);
            throw new DataAccessException("Не вдалося зберегти проєкт «" + project.getName() + "»", e);
        } catch (RuntimeException e) {
            if (isNew) project.setId(0);
            throw e;
        }
        bus.publish("project.saved", project.getName());
        return project.getId();
    }

    public Optional<Project> openProject(long id) {
        Optional<Project> found = projects.findById(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Project project = found.get();
        journal.findByProject(id).forEach(project::addJournalEntry);
        for (LayerRecord r : layers.findByProject(id)) {
            if ("TEXT".equals(r.type())) {
                project.addLayer(layers.load(r, project.getWidth(), project.getHeight()));
            } else {
                LayerProxy proxy = new LayerProxy(r.id(), r.name(), this);
                proxy.setLocked(r.locked());
                proxy.setVisible(r.visible());
                proxy.setOpacity(r.opacity());
                project.addLayer(proxy);
            }
        }
        return Optional.of(project);
    }

    public RasterLayer loadLayer(long layerId) {
        LayerRecord record = layers.findById(layerId)
                .orElseThrow(() -> new DataAccessException("Шар " + layerId + " не знайдено", null));
        loadCount++;
        return (RasterLayer) layers.load(record, 0, 0);
    }

    public int loadCount() { return loadCount; }

    public List<ProjectInfo> listProjects() { return projects.findAll(); }

    public void deleteProject(long id) { projects.delete(id); }
}
