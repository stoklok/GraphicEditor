package ua.kpi.graphedit.service;

import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.LayerProxy;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.model.TextLayer;
import ua.kpi.graphedit.model.TextSpec;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.IService;

import java.util.ArrayList;
import java.util.List;

public class LayerService implements IService {
    private final ProjectService projects;
    private final EventBus bus;
    private final HistoryService history;
    private ILayer selected;

    public LayerService(ProjectService projects, EventBus bus) {
        this.projects = projects;
        this.bus = bus;
        this.history = new HistoryService(projects, bus);
    }

    @Override public String name() { return "LayerService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public HistoryService history() { return history; }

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
        return addText(name, TextSpec.of(text));
    }

    public ILayer addText(String name, TextSpec spec) {
        Project p = projects.requireCurrent();
        return addLayer(new TextLayer(requireName(name), p.getWidth(), p.getHeight(), spec));
    }

    public void updateText(int index, TextSpec spec) {
        ILayer layer = at(index);
        if (!(layer instanceof TextLayer text)) {
            throw new IllegalStateException("Це не текстовий шар");
        }
        if (layer.isLocked()) {
            throw new ua.kpi.graphedit.model.LayerLockedException(layer.getName());
        }
        TextSpec before = text.spec();
        text.setSpec(spec);
        history.record(new SimpleAction("TEXT", "Зміна тексту шару «" + layer.getName() + "»",
                () -> text.setSpec(before), () -> text.setSpec(spec)));
        changed();
    }

    public ILayer rasterize(int index) {
        ILayer layer = at(index);
        if (!(layer instanceof TextLayer text)) {
            throw new IllegalStateException("Растеризувати можна лише текстовий шар");
        }
        if (layer.isLocked()) {
            throw new ua.kpi.graphedit.model.LayerLockedException(layer.getName());
        }
        RasterLayer raster = text.toRaster();
        tracked("RASTERIZE", "Растеризація шару «" + layer.getName() + "»", null, () -> {
            List<ILayer> order = new ArrayList<>(layers());
            order.set(index, raster);
            projects.requireCurrent().replaceLayers(order);
            selected = raster;
        });
        changed();
        return raster;
    }

    public ILayer duplicate(int index) {
        ILayer copy = at(index).clone();
        tracked("LAYER_COPY", "Дублювання шару «" + at(index).getName() + "»", null, () -> {
            projects.requireCurrent().insertLayer(index + 1, copy);
            selected = copy;
        });
        changed();
        return copy;
    }

    public void mergeDown(int index) {
        checkedIndex(index);
        if (index == 0) {
            throw new IllegalArgumentException("Немає нижнього шару, з яким можна злити");
        }
        ILayer upper = at(index), lower = at(index - 1);
        if (upper.isLocked() || lower.isLocked()) {
            throw new IllegalStateException("Заблокований шар не можна зливати");
        }
        RasterLayer target = rasterOf(lower);
        if (target == null) {
            throw new IllegalStateException("Нижній шар не є растровим: злиття неможливе");
        }
        int w = target.width(), h = target.height();
        int[] result = new int[w * h];
        boolean blend = upper.isVisible() && upper.getOpacity() > 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int below = lower.getPixel(x, y);
                if (blend && x < upper.width() && y < upper.height()) {
                    int above = upper.getPixel(x, y);
                    int alpha = (above >>> 24) * upper.getOpacity() / 100;
                    below = DrawingService.over((alpha << 24) | (above & 0xFFFFFF), below);
                }
                result[y * w + x] = below;
            }
        }
        int[] oldPixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                oldPixels[y * w + x] = target.base().getPixel(x, y);
            }
        }
        List<String> oldEffects = target.effects();
        Snapshot before = snapshot();
        writePixels(target, result, w, h);
        target.clearEffects();
        projects.requireCurrent().removeLayer(index);
        selected = lower;
        Snapshot after = snapshot();
        history.record(new SimpleAction("LAYER_MERGE", "Злиття шарів «" + upper.getName() + "» і «" + lower.getName() + "»",
                () -> {
                    writePixels(target, oldPixels, w, h);
                    target.restoreEffects(oldEffects);
                    restore(before);
                },
                () -> {
                    writePixels(target, result, w, h);
                    target.clearEffects();
                    restore(after);
                }));
        changed();
    }

    private static void writePixels(RasterLayer target, int[] pixels, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                target.setPixel(x, y, pixels[y * w + x]);
            }
        }
    }

    private static RasterLayer rasterOf(ILayer layer) {
        if (layer instanceof RasterLayer r) {
            return r;
        }
        if (layer instanceof LayerProxy proxy) {
            return proxy.unwrap();
        }
        return null;
    }

    public void remove(int index) {
        checkedIndex(index);
        if (projects.requireCurrent().getLayers().size() == 1) {
            throw new IllegalArgumentException("Не можна видалити останній шар проєкту");
        }
        String name = at(index).getName();
        tracked("LAYER_REMOVE", "Видалення шару «" + name + "»", null, () -> {
            ILayer removed = projects.requireCurrent().removeLayer(index);
            if (removed == selected) {
                selected = null;
            }
        });
        changed();
    }

    public void move(int from, int to) {
        checkedIndex(from);
        checkedIndex(to);
        String name = at(from).getName();
        tracked("LAYER_MOVE", "Переміщення шару «" + name + "»", null, () -> projects.requireCurrent().moveLayer(from, to));
        changed();
    }

    public void rename(int index, String name) {
        String newName = requireName(name);
        ILayer layer = at(index);
        tracked("LAYER_RENAME", "Перейменування шару «" + layer.getName() + "»", null, () -> layer.setName(newName));
        changed();
    }

    public void setVisible(int index, boolean visible) {
        ILayer layer = at(index);
        tracked("LAYER_VISIBLE", (visible ? "Показ" : "Приховування") + " шару «" + layer.getName() + "»", null,
                () -> layer.setVisible(visible));
        changed();
    }

    public void setLocked(int index, boolean locked) {
        ILayer layer = at(index);
        tracked("LAYER_LOCK", (locked ? "Блокування" : "Розблокування") + " шару «" + layer.getName() + "»", null,
                () -> layer.setLocked(locked));
        changed();
    }

    public void setOpacity(int index, int opacity) {
        if (opacity < 0 || opacity > 100) {
            throw new IllegalArgumentException("Непрозорість має бути від 0 до 100");
        }
        ILayer layer = at(index);
        tracked("LAYER_OPACITY", "Непрозорість шару «" + layer.getName() + "»", "opacity@" + System.identityHashCode(layer),
                () -> layer.setOpacity(opacity));
        changed();
    }

    public ILayer addLayer(ILayer layer) {
        tracked("LAYER_ADD", "Додавання шару «" + layer.getName() + "»", null, () -> {
            projects.requireCurrent().addLayer(layer);
            selected = layer;
        });
        changed();
        return layer;
    }

    private record Props(ILayer layer, String name, boolean visible, boolean locked, int opacity) { }

    private record Snapshot(List<ILayer> order, List<Props> props, ILayer selected) { }

    private Snapshot snapshot() {
        List<ILayer> order = new ArrayList<>(layers());
        List<Props> props = new ArrayList<>();
        for (ILayer l : order) {
            props.add(new Props(l, l.getName(), l.isVisible(), l.isLocked(), l.getOpacity()));
        }
        return new Snapshot(order, props, selected);
    }

    private void restore(Snapshot s) {
        projects.requireCurrent().replaceLayers(s.order());
        for (Props p : s.props()) {
            p.layer().setName(p.name());
            p.layer().setVisible(p.visible());
            p.layer().setLocked(p.locked());
            p.layer().setOpacity(p.opacity());
        }
        selected = s.selected();
    }

    private void tracked(String code, String description, String key, Runnable change) {
        Snapshot before = snapshot();
        change.run();
        Snapshot after = snapshot();
        history.record(new SimpleAction(code, description, key, () -> restore(before), () -> restore(after)));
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
