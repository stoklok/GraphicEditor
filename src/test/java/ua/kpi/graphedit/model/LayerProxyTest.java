package ua.kpi.graphedit.model;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.db.DatabaseContext;
import ua.kpi.graphedit.service.StorageService;
import ua.kpi.graphedit.soa.EventBus;

import static org.junit.jupiter.api.Assertions.*;

class LayerProxyTest {

    private DatabaseContext db;
    private StorageService storage;
    private long layerId;

    @BeforeEach
    void setUp() throws Exception {
        db = new DatabaseContext(":memory:");
        storage = new StorageService(db, new EventBus());
        Project p = new Project("Тест", 4, 4, "#FFFFFF");
        p.addLayer(new RasterLayer("Фон", 4, 4, 0xFFFFFFFF));
        storage.saveProject(p);
        Project reopened = storage.openProject(p.getId()).orElseThrow();
        layerId = ((LayerProxy) reopened.getLayers().get(0)).id();
    }

    @AfterEach
    void tearDown() throws Exception {
        db.close();
    }

    private LayerProxy newProxy() {
        return new LayerProxy(layerId, "Фон", storage);
    }

    @Test
    void pixelsAreLoadedOnlyOnFirstAccess() {
        int before = storage.loadCount();
        LayerProxy proxy = newProxy();
        assertFalse(proxy.isLoaded());
        assertEquals("Фон", proxy.getName());
        assertEquals(before, storage.loadCount());

        proxy.getPixel(0, 0);
        assertEquals(before + 1, storage.loadCount());
        assertTrue(proxy.isLoaded());
    }

    @Test
    void secondAccessDoesNotReload() {
        LayerProxy proxy = newProxy();
        int before = storage.loadCount();
        proxy.getPixel(0, 0);
        proxy.setPixel(1, 1, 0xFFFF0000);
        proxy.getPixel(1, 1);
        assertEquals(before + 1, storage.loadCount());
    }

    @Test
    void lockedLayerRejectsChanges() {
        LayerProxy proxy = newProxy();
        proxy.setLocked(true);
        LayerLockedException e = assertThrows(LayerLockedException.class,
                () -> proxy.setPixel(1, 1, 0xFF00FF00));
        assertEquals("Шар «Фон» заблоковано від редагування", e.getMessage());
        assertEquals(0xFFFFFFFF, proxy.getPixel(1, 1));
    }

    @Test
    void unlockedLayerAllowsDrawing() {
        LayerProxy proxy = newProxy();
        proxy.setLocked(true);
        proxy.setLocked(false);
        proxy.setPixel(2, 2, 0xFF00FF00);
        assertEquals(0xFF00FF00, proxy.getPixel(2, 2));
    }

    @Test
    void cachedPropertiesAreAppliedToLoadedLayer() {
        LayerProxy proxy = newProxy();
        proxy.setLocked(true);
        proxy.setOpacity(40);
        proxy.setVisible(false);
        RasterLayer real = proxy.unwrap();
        assertTrue(real.isLocked());
        assertEquals(40, real.getOpacity());
        assertFalse(real.isVisible());
    }

    @Test
    void cloneIsIndependentUnlockedCopy() {
        LayerProxy proxy = newProxy();
        proxy.setLocked(true);
        ILayer copy = proxy.clone();
        assertTrue(copy instanceof RasterLayer);
        assertEquals("Фон (копія)", copy.getName());
        assertFalse(copy.isLocked());
    }
}
