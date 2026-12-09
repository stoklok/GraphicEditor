package ua.kpi.graphedit.db;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.db.LayerRepository.LayerRecord;
import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.model.TextLayer;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {

    private static DatabaseContext newDb() throws SQLException {
        return new DatabaseContext(":memory:");
    }

    private static int count(DatabaseContext db, String table) throws SQLException {
        try (Statement st = db.connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void schemaIsCreatedAndVersionIsSet() throws SQLException {
        try (DatabaseContext db = newDb()) {
            List<String> tables = new ArrayList<>();
            try (Statement st = db.connection().createStatement();
                 ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
            for (String t : List.of("Projects", "Layers", "LayerImages", "History", "Palettes", "Settings")) {
                assertTrue(tables.contains(t), "немає таблиці " + t);
            }
            try (Statement st = db.connection().createStatement();
                 ResultSet rs = st.executeQuery("PRAGMA user_version")) {
                rs.next();
                assertEquals(1, rs.getInt(1));
            }
        }
    }

    @Test
    void projectRoundTrip() throws SQLException {
        try (DatabaseContext db = newDb()) {
            ProjectRepository repo = new ProjectRepository(db);
            Project p = new Project("Малюнок", 800, 600, "#FFFFFF");
            long id = repo.insert(p);
            assertEquals(id, p.getId());

            Project loaded = repo.findById(id).orElseThrow();
            assertEquals("Малюнок", loaded.getName());
            assertEquals(800, loaded.getWidth());
            assertEquals(600, loaded.getHeight());
            assertEquals("#FFFFFF", loaded.getBackground());
            assertEquals(1, repo.findAll().size());
            assertTrue(repo.findByName("Немає такого").isEmpty());
        }
    }

    @Test
    void projectNameMustBeUnique() throws SQLException {
        try (DatabaseContext db = newDb()) {
            ProjectRepository repo = new ProjectRepository(db);
            repo.insert(new Project("Малюнок", 10, 10, "#FFFFFF"));
            assertThrows(DataAccessException.class,
                    () -> repo.insert(new Project("Малюнок", 20, 20, "#000000")));
        }
    }

    @Test
    void rasterLayerKeepsPixelsEffectsAndParameters() throws SQLException {
        try (DatabaseContext db = newDb()) {
            ProjectRepository projects = new ProjectRepository(db);
            LayerRepository layers = new LayerRepository(db);
            long projectId = projects.insert(new Project("P", 4, 4, "#FFFFFF"));

            RasterLayer original = new RasterLayer("Фон", 4, 4, 0xFFFFFFFF);
            original.setPixel(2, 2, 0xFF3C78C8);
            original.setPixel(0, 0, 0x00000000);
            original.applyEffect(EffectType.SEPIA);
            original.applyEffect(EffectType.NEGATIVE);
            original.setOpacity(70);
            original.setVisible(false);
            original.setLocked(true);
            layers.insert(projectId, 0, original);

            List<LayerRecord> records = layers.findByProject(projectId);
            assertEquals(1, records.size());
            assertEquals("RASTER", records.get(0).type());
            assertEquals("SEPIA,NEGATIVE", records.get(0).effects());

            ILayer loaded = layers.load(records.get(0), 4, 4);
            assertTrue(loaded instanceof RasterLayer);
            RasterLayer copy = (RasterLayer) loaded;
            assertEquals("Фон", copy.getName());
            assertEquals(70, copy.getOpacity());
            assertFalse(copy.isVisible());
            assertTrue(copy.isLocked());
            assertEquals(List.of("SEPIA", "NEGATIVE"), copy.effects());
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    assertEquals(original.getPixel(x, y), copy.getPixel(x, y));
                }
            }
            assertEquals(0xFF667795, copy.getPixel(2, 2));
        }
    }

    @Test
    void textLayerRoundTrip() throws SQLException {
        try (DatabaseContext db = newDb()) {
            ProjectRepository projects = new ProjectRepository(db);
            LayerRepository layers = new LayerRepository(db);
            long projectId = projects.insert(new Project("P", 100, 50, "#FFFFFF"));
            layers.insert(projectId, 0, new TextLayer("Підпис", 100, 50, "Привіт"));

            LayerRecord record = layers.findByProject(projectId).get(0);
            assertEquals("TEXT", record.type());
            TextLayer loaded = (TextLayer) layers.load(record, 100, 50);
            assertEquals("Привіт", loaded.getText());
            assertEquals("Підпис", loaded.getName());
        }
    }

    @Test
    void layersAreReturnedInStackOrder() throws SQLException {
        try (DatabaseContext db = newDb()) {
            ProjectRepository projects = new ProjectRepository(db);
            LayerRepository layers = new LayerRepository(db);
            long projectId = projects.insert(new Project("P", 4, 4, "#FFFFFF"));
            layers.insert(projectId, 1, new RasterLayer("Верхній", 4, 4, 0));
            layers.insert(projectId, 0, new RasterLayer("Нижній", 4, 4, 0));
            List<LayerRecord> records = layers.findByProject(projectId);
            assertEquals("Нижній", records.get(0).name());
            assertEquals("Верхній", records.get(1).name());
        }
    }

    @Test
    void foreignKeysAreEnforced() throws SQLException {
        try (DatabaseContext db = newDb()) {
            LayerRepository layers = new LayerRepository(db);
            assertThrows(DataAccessException.class,
                    () -> layers.insert(999, 0, new RasterLayer("Сирота", 4, 4, 0)));
        }
    }

    @Test
    void deletingProjectRemovesLayersAndImages() throws SQLException {
        try (DatabaseContext db = newDb()) {
            ProjectRepository projects = new ProjectRepository(db);
            LayerRepository layers = new LayerRepository(db);
            long projectId = projects.insert(new Project("P", 4, 4, "#FFFFFF"));
            layers.insert(projectId, 0, new RasterLayer("Фон", 4, 4, 0xFFFFFFFF));
            assertEquals(1, count(db, "Layers"));
            assertEquals(1, count(db, "LayerImages"));

            projects.delete(projectId);
            assertEquals(0, count(db, "Projects"));
            assertEquals(0, count(db, "Layers"));
            assertEquals(0, count(db, "LayerImages"));
        }
    }

    @Test
    void failedTransactionIsRolledBack() throws SQLException {
        try (DatabaseContext db = newDb()) {
            ProjectRepository projects = new ProjectRepository(db);
            assertThrows(IllegalStateException.class, () -> db.inTransaction(c -> {
                projects.insert(new Project("P", 4, 4, "#FFFFFF"));
                throw new IllegalStateException("збій під час збереження");
            }));
            assertEquals(0, count(db, "Projects"));

            db.inTransaction(c -> projects.insert(new Project("P", 4, 4, "#FFFFFF")));
            assertEquals(1, count(db, "Projects"));
        }
    }
}
