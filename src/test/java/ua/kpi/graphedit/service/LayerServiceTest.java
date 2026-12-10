package ua.kpi.graphedit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.TextLayer;
import ua.kpi.graphedit.soa.EventBus;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LayerServiceTest {

    private EventBus bus;
    private ProjectService projects;
    private LayerService layers;
    private List<Object> changes;

    @BeforeEach
    void setUp() {
        bus = new EventBus();
        projects = new ProjectService(new StorageService(null, bus), bus);
        layers = new LayerService(projects, bus);
        projects.createProject("P", 4, 4, "#FFFFFF");
        changes = new ArrayList<>();
        bus.subscribe("layer.changed", changes::add);
    }

    @Test
    void addedLayerBecomesActiveAndIsOnTop() {
        ILayer layer = layers.addRaster("Малюнок");
        assertEquals(2, layers.layers().size());
        assertSame(layer, layers.active());
        assertEquals(1, layers.activeIndex());
        assertEquals(0, layer.getPixel(0, 0));
        assertEquals(1, changes.size());
    }

    @Test
    void textLayerKeepsText() {
        ILayer layer = layers.addText("Підпис", "Привіт");
        assertEquals("Привіт", ((TextLayer) layer).getText());
    }

    @Test
    void duplicateInsertsCopyAboveOriginal() {
        layers.addRaster("Верх");
        ILayer copy = layers.duplicate(0);
        assertEquals("Фон (копія)", copy.getName());
        assertEquals(3, layers.layers().size());
        assertSame(copy, layers.layers().get(1));
        assertSame(copy, layers.active());
    }

    @Test
    void removingActiveLayerSelectsTopOne() {
        layers.addRaster("Верх");
        layers.remove(1);
        assertEquals(1, layers.layers().size());
        assertEquals("Фон", layers.active().getName());
    }

    @Test
    void moveReordersLayers() {
        layers.addRaster("A");
        layers.addRaster("B");
        layers.move(0, 2);
        assertEquals("A", layers.layers().get(0).getName());
        assertEquals("Фон", layers.layers().get(2).getName());
    }

    @Test
    void propertiesAreChangedThroughService() {
        layers.rename(0, " Тло ");
        layers.setVisible(0, false);
        layers.setLocked(0, true);
        layers.setOpacity(0, 55);
        ILayer l = layers.layers().get(0);
        assertEquals("Тло", l.getName());
        assertFalse(l.isVisible());
        assertTrue(l.isLocked());
        assertEquals(55, l.getOpacity());
        assertEquals(4, changes.size());
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> layers.setOpacity(0, 101));
        assertThrows(IllegalArgumentException.class, () -> layers.setOpacity(0, -1));
        assertThrows(IllegalArgumentException.class, () -> layers.rename(0, "  "));
        assertThrows(IllegalArgumentException.class, () -> layers.remove(5));
        assertThrows(IllegalArgumentException.class, () -> layers.move(0, 3));
        assertThrows(IllegalArgumentException.class, () -> layers.addRaster(null));
        assertTrue(changes.isEmpty());
    }

    @Test
    void lastLayerCannotBeRemoved() {
        assertThrows(IllegalArgumentException.class, () -> layers.remove(0));
        assertEquals(1, layers.layers().size());
    }

    @Test
    void selectChangesActiveLayer() {
        layers.addRaster("Верх");
        int changesBefore = changes.size();
        List<Object> selected = new ArrayList<>();
        bus.subscribe("layer.selected", selected::add);
        layers.select(0);
        assertEquals("Фон", layers.active().getName());
        assertEquals(changesBefore, changes.size());
        assertEquals(List.of("Фон"), selected);
    }

    @Test
    void operationsNeedOpenProject() {
        projects.close();
        assertThrows(IllegalStateException.class, () -> layers.addRaster("X"));
        assertThrows(IllegalStateException.class, layers::active);
    }

    @Test
    void mergeDownBlendsUpperIntoLowerAndRemovesIt() {
        ILayer top = layers.addRaster("Верх");
        top.setPixel(1, 1, 0xFFFF0000);
        top.setPixel(2, 2, 0x80FF0000);
        layers.mergeDown(1);
        assertEquals(1, layers.layers().size());
        assertEquals(0xFFFF0000, layers.layers().get(0).getPixel(1, 1));
        int mixed = layers.layers().get(0).getPixel(2, 2);
        assertEquals(0xFF, mixed >>> 24);
        assertTrue(((mixed >> 16) & 0xFF) > 200 && ((mixed >> 8) & 0xFF) < 130);
        assertEquals(0xFFFFFFFF, layers.layers().get(0).getPixel(0, 0));
        assertSame(layers.layers().get(0), layers.active());
    }

    @Test
    void mergeDownAppliesUpperOpacityAndSkipsHiddenLayer() {
        ILayer top = layers.addRaster("Верх");
        top.setPixel(0, 0, 0xFF000000);
        top.setOpacity(50);
        layers.mergeDown(1);
        int v = layers.layers().get(0).getPixel(0, 0) & 0xFF;
        assertTrue(v > 120 && v < 135, "очікувався середній сірий, а не " + v);

        ILayer hidden = layers.addRaster("Прихований");
        hidden.setPixel(3, 3, 0xFF00FF00);
        hidden.setVisible(false);
        layers.mergeDown(1);
        assertEquals(0xFFFFFFFF, layers.layers().get(0).getPixel(3, 3));
        assertEquals(1, layers.layers().size());
    }

    @Test
    void mergeDownBakesEffectsOfLowerLayer() {
        ILayer lower = layers.layers().get(0);
        ((ua.kpi.graphedit.model.RasterLayer) lower).applyEffect(ua.kpi.graphedit.effects.EffectType.NEGATIVE);
        layers.addRaster("Верх");
        layers.mergeDown(1);
        ua.kpi.graphedit.model.RasterLayer merged = (ua.kpi.graphedit.model.RasterLayer) layers.layers().get(0);
        assertTrue(merged.effects().isEmpty());
        assertEquals(0xFF000000, merged.getPixel(0, 0));
    }

    @Test
    void mergeDownRejectsBottomLockedAndTextLayers() {
        assertThrows(IllegalArgumentException.class, () -> layers.mergeDown(0));
        layers.addRaster("Верх");
        layers.setLocked(1, true);
        assertThrows(IllegalStateException.class, () -> layers.mergeDown(1));
        layers.setLocked(1, false);
        layers.addText("Текст", "abc");
        layers.addRaster("Ще");
        assertThrows(IllegalStateException.class, () -> layers.mergeDown(3));
    }

    @Test
    void mergeDownCanBeUndoneAndRedone() {
        ILayer top = layers.addRaster("Верх");
        top.setPixel(1, 1, 0xFFFF0000);
        ua.kpi.graphedit.model.RasterLayer bottom = (ua.kpi.graphedit.model.RasterLayer) layers.layers().get(0);
        bottom.applyEffect(ua.kpi.graphedit.effects.EffectType.NEGATIVE);
        layers.history().clear();
        layers.mergeDown(1);
        assertEquals(1, layers.layers().size());
        assertTrue(layers.history().undo());
        assertEquals(2, layers.layers().size());
        assertEquals(java.util.List.of("NEGATIVE"), bottom.effects());
        assertEquals(0xFFFFFFFF, bottom.base().getPixel(1, 1));
        assertSame(top, layers.layers().get(1));
        assertTrue(layers.history().redo());
        assertEquals(1, layers.layers().size());
        assertTrue(bottom.effects().isEmpty());
        assertEquals(0xFFFF0000, bottom.getPixel(1, 1));
    }
}
