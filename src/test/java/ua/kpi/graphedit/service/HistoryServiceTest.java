package ua.kpi.graphedit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.JournalEntry;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.model.TextLayer;
import ua.kpi.graphedit.model.TextSpec;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.style.StyleFactory;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoryServiceTest {
    private ProjectService projects;
    private LayerService layers;
    private DrawingService drawing;
    private EffectService effects;
    private HistoryService history;

    @BeforeEach
    void setUp() {
        EventBus bus = new EventBus();
        projects = new ProjectService(new StorageService(null, bus), bus);
        layers = new LayerService(projects, bus);
        drawing = new DrawingService(layers, new StyleFactory());
        effects = new EffectService(layers);
        history = layers.history();
        projects.createProject("P", 10, 10, "#FFFFFF");
        drawing.setColor(0xFFFF0000);
    }

    @Test
    void drawingEffectsAndLayerOperationsShareOneHistory() {
        drawing.draw(DrawingService.LINE, 0, 0, 5, 0);
        effects.apply(EffectType.NEGATIVE);
        layers.addRaster("Верх");
        assertFalse(history.undoDescription().isEmpty());
        assertEquals(2, layers.layers().size());

        assertTrue(history.undo());
        assertEquals(1, layers.layers().size());
        assertTrue(history.undo());
        assertTrue(effects.applied().isEmpty());
        assertTrue(history.undo());
        assertEquals(0xFFFFFFFF, layers.active().getPixel(2, 0));
        assertFalse(history.undo());

        assertTrue(history.redo());
        assertEquals(0xFFFF0000, layers.active().getPixel(2, 0));
        assertTrue(history.redo());
        assertEquals(List.of("NEGATIVE"), effects.applied());
        assertTrue(history.redo());
        assertEquals(2, layers.layers().size());
    }

    @Test
    void removeMoveRenameAndToggleAreUndoable() {
        ILayer a = layers.addRaster("A");
        ILayer b = layers.addRaster("B");
        history.clear();

        layers.rename(1, "Новий");
        layers.setVisible(1, false);
        layers.setLocked(1, true);
        layers.move(1, 2);
        layers.remove(0);
        assertEquals(2, layers.layers().size());

        for (int i = 0; i < 5; i++) {
            assertTrue(history.undo());
        }
        assertFalse(history.canUndo());
        assertEquals(3, layers.layers().size());
        assertSame(a, layers.layers().get(1));
        assertSame(b, layers.layers().get(2));
        assertEquals("A", a.getName());
        assertTrue(a.isVisible());
        assertFalse(a.isLocked());
    }

    @Test
    void duplicateIsUndoable() {
        history.clear();
        layers.duplicate(0);
        assertEquals(2, layers.layers().size());
        history.undo();
        assertEquals(1, layers.layers().size());
        history.redo();
        assertEquals(2, layers.layers().size());
    }

    @Test
    void opacityDragIsOneStep() {
        history.clear();
        for (int value = 90; value >= 40; value -= 10) {
            layers.setOpacity(0, value);
        }
        assertEquals(40, layers.layers().get(0).getOpacity());
        history.undo();
        assertEquals(100, layers.layers().get(0).getOpacity());
        assertFalse(history.canUndo());
        history.redo();
        assertEquals(40, layers.layers().get(0).getOpacity());
    }

    @Test
    void opacityOfDifferentLayersIsNotMerged() {
        layers.addRaster("B");
        history.clear();
        layers.setOpacity(0, 50);
        layers.setOpacity(1, 60);
        history.undo();
        assertEquals(50, layers.layers().get(0).getOpacity());
        assertEquals(100, layers.layers().get(1).getOpacity());
    }

    @Test
    void clearingEffectsIsUndoable() {
        effects.apply(EffectType.SEPIA);
        effects.apply(EffectType.BLUR);
        effects.clear();
        assertTrue(effects.applied().isEmpty());
        history.undo();
        assertEquals(List.of("SEPIA", "BLUR"), effects.applied());
    }

    @Test
    void newActionDropsRedoAndDescriptionsAreShown() {
        drawing.draw(DrawingService.RECT, 1, 1, 4, 4);
        assertTrue(history.undoDescription().startsWith("Прямокутник"));
        history.undo();
        assertTrue(history.canRedo());
        assertTrue(history.redoDescription().startsWith("Прямокутник"));
        layers.addRaster("X");
        assertFalse(history.canRedo());
        assertEquals("", history.redoDescription());
    }

    @Test
    void openingProjectClearsHistory() {
        drawing.draw(DrawingService.LINE, 0, 0, 3, 3);
        assertTrue(history.canUndo());
        projects.createProject("Q", 5, 5, "#FFFFFF");
        assertFalse(history.canUndo());
    }

    @Test
    void journalRecordsActionsUndoAndRedo() {
        drawing.draw(DrawingService.LINE, 0, 0, 3, 3);
        layers.addRaster("Верх");
        history.undo();
        history.redo();
        List<JournalEntry> journal = projects.requireCurrent().getJournal();
        assertEquals(List.of("DRAW", "LAYER_ADD", "UNDO", "REDO"),
                journal.stream().map(JournalEntry::action).toList());
        assertTrue(journal.get(2).description().startsWith("Скасовано: Додавання шару"));
        assertNotNull(journal.get(0).time());
    }

    @Test
    void journalIsLimited() {
        for (int i = 0; i < ua.kpi.graphedit.model.Project.MAX_JOURNAL + 20; i++) {
            layers.rename(0, "Шар " + i);
        }
        assertEquals(ua.kpi.graphedit.model.Project.MAX_JOURNAL, projects.requireCurrent().getJournal().size());
    }

    @Test
    void textLayerRendersAndCanBeEdited() {
        TextLayer text = (TextLayer) layers.addText("Напис", new TextSpec("Hi", "SansSerif", 20, true, false, 0xFF0000FF, 2, 3));
        boolean found = false;
        for (int y = 3; y < 30 && !found; y++) {
            for (int x = 2; x < 30 && !found; x++) {
                found = text.getPixel(x, y) != 0;
            }
        }
        assertTrue(found);
        assertEquals(0, text.getPixel(0, 0));
        assertTrue(text.contains(3, 4));
        assertFalse(text.contains(0, 0));

        TextSpec old = text.spec();
        layers.updateText(layers.activeIndex(), old.withText("Інший").at(5, 5));
        assertEquals("Інший", text.getText());
        history.undo();
        assertEquals("Hi", text.getText());
        assertEquals(2, text.spec().x());
        history.redo();
        assertEquals("Інший", text.getText());
    }

    @Test
    void updateTextRejectsRasterAndLockedLayers() {
        assertThrows(IllegalStateException.class, () -> layers.updateText(0, TextSpec.of("a")));
        layers.addText("T", "abc");
        layers.setLocked(layers.activeIndex(), true);
        assertThrows(ua.kpi.graphedit.model.LayerLockedException.class,
                () -> layers.updateText(layers.activeIndex(), TextSpec.of("b")));
    }

    @Test
    void rasterizeTurnsTextIntoPixelsAndIsUndoable() {
        layers.addText("T", new TextSpec("Hello", "SansSerif", 24, false, false, 0xFF000000, 0, 0));
        int index = layers.activeIndex();
        ILayer raster = layers.rasterize(index);
        assertTrue(raster instanceof RasterLayer);
        assertSame(raster, layers.active());
        boolean any = false;
        for (int y = 0; y < 10 && !any; y++) {
            for (int x = 0; x < 10 && !any; x++) {
                any = raster.getPixel(x, y) != 0;
            }
        }
        assertTrue(any);
        drawing.draw(DrawingService.LINE, 0, 9, 9, 9);
        history.undo();
        history.undo();
        assertTrue(layers.layers().get(index) instanceof TextLayer);
        assertThrows(IllegalStateException.class, () -> layers.rasterize(0));
    }

    @Test
    void textSpecEncodesAndDecodes() {
        TextSpec spec = new TextSpec("a\nb", "Serif", 30, true, true, 0xFF112233, -4, 7);
        assertEquals(spec, TextSpec.decode("a\nb", spec.encodeFont()));
        assertEquals(TextSpec.of("x"), TextSpec.decode("x", null));
        assertEquals(TextSpec.of("x"), TextSpec.decode("x", "зіпсовано"));
        assertThrows(IllegalArgumentException.class, () -> new TextSpec("a", "A|B", 10, false, false, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new TextSpec("a", "A", 0, false, false, 0, 0, 0));
    }

    @Test
    void multilineTextIsTaller() {
        TextLayer one = new TextLayer("1", 100, 100, TextSpec.of("A"));
        TextLayer two = new TextLayer("2", 100, 100, TextSpec.of("A\nA"));
        int lowest1 = lowestOpaqueRow(one), lowest2 = lowestOpaqueRow(two);
        assertTrue(lowest2 > lowest1 + 10);
    }

    private static int lowestOpaqueRow(TextLayer layer) {
        int last = -1;
        for (int y = 0; y < layer.height(); y++) {
            for (int x = 0; x < layer.width(); x++) {
                if (layer.getPixel(x, y) != 0) {
                    last = y;
                }
            }
        }
        return last;
    }

    @Test
    void mergingTextLayerIntoRasterWorks() {
        layers.addText("T", new TextSpec("W", "SansSerif", 24, true, false, 0xFFFF0000, 0, 0));
        layers.mergeDown(1);
        assertEquals(1, layers.layers().size());
        boolean red = false;
        for (int y = 0; y < 10 && !red; y++) {
            for (int x = 0; x < 10 && !red; x++) {
                red = (layers.layers().get(0).getPixel(x, y) & 0xFFFFFF) == 0xFF0000;
            }
        }
        assertTrue(red);
    }

    @Test
    void previewShowsEffectWithoutChangingLayer() {
        layers.layers().get(0).setPixel(0, 0, 0xFF3C78C8);
        BufferedImage[] images = effects.preview(EffectType.GRAYSCALE, 100);
        assertEquals(10, images[0].getWidth());
        assertEquals(0xFF3C78C8, images[0].getRGB(0, 0));
        assertEquals(0xFF6F6F6F, images[1].getRGB(0, 0));
        assertTrue(effects.applied().isEmpty());
        assertFalse(history.canUndo() && history.undoDescription().startsWith("Ефект"));
    }

    @Test
    void previewIsDownscaledForLargeLayers() {
        projects.createProject("Big", 1000, 500, "#FFFFFF");
        BufferedImage[] images = effects.preview(EffectType.SEPIA, 100);
        assertEquals(100, images[0].getWidth());
        assertEquals(50, images[0].getHeight());
        assertThrows(IllegalArgumentException.class, () -> effects.preview(null, 100));
        assertThrows(IllegalArgumentException.class, () -> effects.preview(EffectType.SEPIA, 0));
    }

    @Test
    void previewOfTextLayerIsRejected() {
        layers.addText("T", "x");
        assertThrows(IllegalStateException.class, () -> effects.preview(EffectType.BLUR, 50));
    }
}
