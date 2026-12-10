package ua.kpi.graphedit.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Project {
    public static final int MAX_SIZE = 8000;
    public static final int MAX_JOURNAL = 500;

    private long id;
    private final String name;
    private final int width;
    private final int height;
    private final String background;
    private final List<ILayer> layers = new ArrayList<>();
    private final List<JournalEntry> journal = new ArrayList<>();

    public Project(String name, int width, int height, String background) {
        if (width < 1 || width > MAX_SIZE || height < 1 || height > MAX_SIZE) {
            throw new IllegalArgumentException(
                    "Ширина й висота мають бути від 1 до " + MAX_SIZE + " пікселів");
        }
        this.name = name;
        this.width = width;
        this.height = height;
        this.background = background;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public String getBackground() { return background; }

    public List<ILayer> getLayers() {
        return Collections.unmodifiableList(layers);
    }

    public List<JournalEntry> getJournal() {
        return Collections.unmodifiableList(journal);
    }

    public void addJournalEntry(JournalEntry entry) {
        journal.add(entry);
        while (journal.size() > MAX_JOURNAL) {
            journal.remove(0);
        }
    }

    public void replaceLayers(List<ILayer> order) {
        layers.clear();
        layers.addAll(order);
    }

    public void addLayer(ILayer layer) {
        layers.add(layer);
    }

    public void insertLayer(int index, ILayer layer) {
        layers.add(index, layer);
    }

    public ILayer removeLayer(int index) {
        return layers.remove(index);
    }

    public void moveLayer(int from, int to) {
        layers.add(to, layers.remove(from));
    }
}
