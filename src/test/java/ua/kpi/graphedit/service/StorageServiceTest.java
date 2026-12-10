package ua.kpi.graphedit.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.db.DataAccessException;
import ua.kpi.graphedit.db.DatabaseContext;
import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.LayerProxy;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.EventBus;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StorageServiceTest {

    private DatabaseContext db;
    private EventBus bus;
    private StorageService storage;

    @BeforeEach
    void setUp() throws Exception {
        db = new DatabaseContext(":memory:");
        bus = new EventBus();
        storage = new StorageService(db, bus);
    }

    @AfterEach
    void tearDown() throws Exception {
        db.close();
    }

    private static Project sample() {
        Project p = new Project("Малюнок", 4, 4, "#FFFFFF");
        RasterLayer bg = new RasterLayer("Фон", 4, 4, 0xFFFFFFFF);
        bg.setPixel(1, 1, 0xFFFF0000);
        RasterLayer top = new RasterLayer("Верх", 4, 4, 0xFF3C78C8);
        top.applyEffect(EffectType.SEPIA);
        top.setOpacity(70);
        top.setLocked(true);
        p.addLayer(bg);
        p.addLayer(top);
        return p;
    }

    @Test
    void openedProjectLoadsPixelsLazily() {
        Project p = sample();
        long id = storage.saveProject(p);
        int before = storage.loadCount();

        Project opened = storage.openProject(id).orElseThrow();
        assertEquals(2, opened.getLayers().size());
        assertEquals("Фон", opened.getLayers().get(0).getName());
        assertEquals(70, opened.getLayers().get(1).getOpacity());
        assertTrue(opened.getLayers().get(1).isLocked());
        assertEquals(before, storage.loadCount());

        assertEquals(0xFFFF0000, opened.getLayers().get(0).getPixel(1, 1));
        assertEquals(before + 1, storage.loadCount());
    }

    @Test
    void effectsSurviveRoundTrip() {
        Project p = sample();
        long id = storage.saveProject(p);
        RasterLayer top = ((LayerProxy) storage.openProject(id).orElseThrow()
                .getLayers().get(1)).unwrap();
        assertEquals(List.of("SEPIA"), top.effects().stream().map(String::toUpperCase).toList());
        assertEquals(0xFF99886A, top.getPixel(0, 0));
    }

    @Test
    void resavingKeepsPixelsOfUntouchedProxies() {
        long id = storage.saveProject(sample());
        Project opened = storage.openProject(id).orElseThrow();
        storage.saveProject(opened);
        Project again = storage.openProject(id).orElseThrow();
        assertEquals(0xFFFF0000, again.getLayers().get(0).getPixel(1, 1));
        assertEquals(2, again.getLayers().size());
    }

    @Test
    void removedLayerIsPersisted() {
        long id = storage.saveProject(sample());
        Project opened = storage.openProject(id).orElseThrow();
        opened.removeLayer(0);
        storage.saveProject(opened);
        Project again = storage.openProject(id).orElseThrow();
        assertEquals(1, again.getLayers().size());
        assertEquals("Верх", again.getLayers().get(0).getName());
    }

    @Test
    void failedSaveKeepsPreviousVersion() {
        long id = storage.saveProject(sample());
        Project opened = storage.openProject(id).orElseThrow();
        RasterLayer broken = new RasterLayer("temp", 4, 4, 0xFF000000);
        broken.setName(null);
        opened.addLayer(broken);
        assertThrows(RuntimeException.class, () -> storage.saveProject(opened));

        Project again = storage.openProject(id).orElseThrow();
        assertEquals(2, again.getLayers().size());
        assertEquals(0xFFFF0000, again.getLayers().get(0).getPixel(1, 1));
    }

    @Test
    void failedFirstSaveResetsProjectId() {
        Project p = sample();
        RasterLayer broken = new RasterLayer("temp", 4, 4, 0xFF000000);
        broken.setName(null);
        p.addLayer(broken);
        assertThrows(RuntimeException.class, () -> storage.saveProject(p));
        assertEquals(0, p.getId());
        assertTrue(storage.listProjects().isEmpty());
    }

    @Test
    void eventsArePublished() {
        List<String> topics = new ArrayList<>();
        bus.subscribe("project.saved", o -> topics.add("saved:" + o));
        bus.subscribe("project.opened", o -> topics.add("opened:" + o));
        long id = storage.saveProject(sample());
        storage.openProject(id);
        assertEquals(List.of("saved:Малюнок", "opened:Малюнок"), topics);
    }

    @Test
    void duplicateProjectNameIsRejectedWithClearMessage() {
        storage.saveProject(sample());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> storage.saveProject(sample()));
        assertEquals("Проєкт з назвою «Малюнок» уже існує", e.getMessage());
        assertEquals(1, storage.listProjects().size());
    }

    @Test
    void listAndDelete() {
        long id = storage.saveProject(sample());
        assertEquals(1, storage.listProjects().size());
        storage.deleteProject(id);
        assertTrue(storage.listProjects().isEmpty());
        assertTrue(storage.openProject(id).isEmpty());
    }
}
