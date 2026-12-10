package ua.kpi.graphedit.service;

import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.model.TextLayer;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.IService;

import java.util.List;

public class LayerService implements IService {
    private final ProjectService projects;
    private final EventBus bus;
    private ILayer selected;

    public LayerService(ProjectService projects, EventBus bus) {
        this.projects = projects;
        this.bus = bus;
    }

    @Override public String name() { return "LayerService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public List<ILayer> layers() { return projects.requireCurrent().getLayers(); }

    public ILayer active() {
        List<ILayer> layers = layers();
        if (layers.isEmpty()) {
            throw new IllegalStateException("У проєкті немає шарів");
        }
        if (selected == null || !layers.contains(selected)) {
            selected = layers.get(layers.size() - 1);
        }
        return selected;
    }

    public int activeIndex() { return layers().indexOf(active()); }

    public void select(int index) {
        selected = at(index);
        bus.publish("layer.selected", selected.getName());
    }

    public ILayer addRaster(String name) {
        Project p = projects.requireCurrent();
        ILayer layer = new RasterLayer(requireName(name), p.getWidth(), p.getHeight(), 0);
        return addLayer(layer);
    }

    public ILayer addText(String name, String text) {
        Project p = projects.requireCurrent();
        return addLayer(new TextLayer(requireName(name), p.getWidth(), p.getHeight(), text));
    }

    public ILayer duplicate(int index) {
        ILayer copy = at(index).clone();
        projects.requireCurrent().insertLayer(index + 1, copy);
        selected = copy;
        changed();
        return copy;
    }

    public void remove(int index) {
        checkedIndex(index);
        if (projects.requireCurrent().getLayers().size() == 1) {
            throw new IllegalArgumentException("Не можна видалити останній шар проєкту");
        }
        ILayer removed = projects.requireCurrent().removeLayer(index);
        if (removed == selected) {
            selected = null;
        }
        changed();
    }

    public void move(int from, int to) {
        checkedIndex(from);
        checkedIndex(to);
        projects.requireCurrent().moveLayer(from, to);
        changed();
    }

    public void rename(int index, String name) {
        at(index).setName(requireName(name));
        changed();
    }

    public void setVisible(int index, boolean visible) {
        at(index).setVisible(visible);
        changed();
    }

    public void setLocked(int index, boolean locked) {
        at(index).setLocked(locked);
        changed();
    }

    public void setOpacity(int index, int opacity) {
        if (opacity < 0 || opacity > 100) {
            throw new IllegalArgumentException("Непрозорість має бути від 0 до 100");
        }
        at(index).setOpacity(opacity);
        changed();
    }

    public ILayer addLayer(ILayer layer) {
        projects.requireCurrent().addLayer(layer);
        selected = layer;
        changed();
        return layer;
    }

    private ILayer at(int index) {
        return projects.requireCurrent().getLayers().get(checkedIndex(index));
    }

    private int checkedIndex(int index) {
        int size = projects.requireCurrent().getLayers().size();
        if (index < 0 || index >= size) {
            throw new IllegalArgumentException("Немає шару з номером " + index);
        }
        return index;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Назва шару не може бути порожньою");
        }
        return name.trim();
    }

    public void notifyChanged() {
        changed();
    }

    private void changed() {
        bus.publish("layer.changed", projects.requireCurrent().getName());
    }
}
