package ua.kpi.graphedit.service;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.db.DatabaseContext;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.soa.EventBus;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProjectServiceTest {

    private static ProjectService withoutDb(EventBus bus) {
        return new ProjectService(new StorageService(null, bus), bus);
    }

    @Test
    void newProjectHasFilledBackgroundLayer() {
        ProjectService service = withoutDb(new EventBus());
        Project p = service.createProject("  Малюнок ", 10, 5, "#3C78C8");
        assertEquals("Малюнок", p.getName());
        assertEquals(1, p.getLayers().size());
        assertEquals("Фон", p.getLayers().get(0).getName());
        assertEquals(0xFF3C78C8, p.getLayers().get(0).getPixel(9, 4));
        assertSame(p, service.requireCurrent());
    }

    @Test
    void invalidInputIsRejected() {
        ProjectService service = withoutDb(new EventBus());
        assertThrows(IllegalArgumentException.class, () -> service.createProject(" ", 10, 10, "#FFFFFF"));
        assertThrows(IllegalArgumentException.class, () -> service.createProject("P", 10, 10, "white"));
        assertThrows(IllegalArgumentException.class, () -> service.createProject("P", 0, 10, "#FFFFFF"));
        assertFalse(service.hasCurrent());
    }

    @Test
    void noCurrentProjectMeansError() {
        ProjectService service = withoutDb(new EventBus());
        assertFalse(service.hasCurrent());
        assertThrows(IllegalStateException.class, service::requireCurrent);
        assertThrows(IllegalStateException.class, service::save);
    }

    @Test
    void closeForgetsCurrentProject() {
        ProjectService service = withoutDb(new EventBus());
        service.createProject("P", 4, 4, "#FFFFFF");
        service.close();
        assertFalse(service.hasCurrent());
    }

    @Test
    void closePublishesClosedEventOnce() {
        EventBus bus = new EventBus();
        List<Object> events = new ArrayList<>();
        bus.subscribe("project.closed", events::add);
        ProjectService service = withoutDb(bus);
        service.createProject("P", 4, 4, "#FFFFFF");
        service.close();
        service.close();
        assertEquals(List.of("P"), events);
    }

    @Test
    void createPublishesOpenedEvent() {
        EventBus bus = new EventBus();
        List<Object> events = new ArrayList<>();
        bus.subscribe("project.opened", events::add);
        withoutDb(bus).createProject("P", 4, 4, "#FFFFFF");
        assertEquals(List.of("P"), events);
    }

    @Test
    void parseColorGivesOpaqueArgb() {
        assertEquals(0xFF000000, ProjectService.parseColor("#000000"));
        assertEquals(0xFFFFFFFF, ProjectService.parseColor("#ffffff"));
        assertThrows(IllegalArgumentException.class, () -> ProjectService.parseColor("#FFF"));
        assertThrows(IllegalArgumentException.class, () -> ProjectService.parseColor(null));
    }

    @Test
    void saveOpenAndDeleteWithRealStorage() throws Exception {
        try (DatabaseContext db = new DatabaseContext(":memory:")) {
            EventBus bus = new EventBus();
            ProjectService service = new ProjectService(new StorageService(db, bus), bus);
            service.createProject("Збережений", 6, 6, "#FF0000");
            long id = service.save();
            assertTrue(id > 0);

            service.close();
            List<Object> opened = new ArrayList<>();
            bus.subscribe("project.opened", opened::add);
            Project reopened = service.open(id).orElseThrow();
            assertEquals(List.of("Збережений"), opened);
            assertSame(reopened, service.requireCurrent());
            assertEquals("Збережений", reopened.getName());
            assertEquals(0xFFFF0000, reopened.getLayers().get(0).getPixel(0, 0));
            assertEquals(1, service.list().size());

            service.delete(id);
            assertFalse(service.hasCurrent());
            assertTrue(service.list().isEmpty());
            assertTrue(service.open(id).isEmpty());
        }
    }
}
