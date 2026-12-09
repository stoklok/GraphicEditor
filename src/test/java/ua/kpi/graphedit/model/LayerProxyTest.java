package ua.kpi.graphedit.model;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.service.StorageService;

import static org.junit.jupiter.api.Assertions.*;

class LayerProxyTest {

    private final StorageService storage = new StorageService();

    private LayerProxy newProxy() {
        storage.saveLayerSize(1, 4, 4, 0xFFFFFFFF);
        return new LayerProxy(1, "Фон", storage);
    }

    @Test
    void pixelsAreLoadedOnlyOnFirstAccess() {
        LayerProxy proxy = newProxy();
        assertEquals(0, storage.loadCount());
        assertFalse(proxy.isLoaded());
        assertEquals("Фон", proxy.getName());
        assertEquals(0, storage.loadCount());

        proxy.getPixel(0, 0);
        assertEquals(1, storage.loadCount());
        assertTrue(proxy.isLoaded());
    }

    @Test
    void secondAccessDoesNotReload() {
        LayerProxy proxy = newProxy();
        proxy.getPixel(0, 0);
        proxy.setPixel(1, 1, 0xFFFF0000);
        proxy.getPixel(1, 1);
        assertEquals(1, storage.loadCount());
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
    void cloneIsIndependentUnlockedCopy() {
        LayerProxy proxy = newProxy();
        proxy.setLocked(true);
        ILayer copy = proxy.clone();
        assertTrue(copy instanceof RasterLayer);
        assertEquals("Фон (копія)", copy.getName());
        assertFalse(copy.isLocked());
    }
}
