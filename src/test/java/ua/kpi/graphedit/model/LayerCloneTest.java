package ua.kpi.graphedit.model;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.effects.NegativeEffect;
import ua.kpi.graphedit.effects.SepiaEffect;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LayerCloneTest {

    @Test
    void copyGetsSuffixAndIsUnlocked() {
        RasterLayer original = new RasterLayer("Фон", 4, 4, 0xFFFFFFFF);
        original.setLocked(true);
        RasterLayer copy = original.clone();
        assertEquals("Фон (копія)", copy.getName());
        assertFalse(copy.isLocked());
        assertTrue(original.isLocked());
    }

    @Test
    void copyKeepsPixelsEffectsAndParameters() {
        RasterLayer original = new RasterLayer("Фон", 4, 4, 0xFFFFFFFF);
        original.setPixel(2, 2, 0xFF3C78C8);
        original.applyEffect("сепія", SepiaEffect::new);
        original.applyEffect("негатив", NegativeEffect::new);
        original.setOpacity(60);
        original.setVisible(false);

        RasterLayer copy = original.clone();
        assertEquals(original.getPixel(2, 2), copy.getPixel(2, 2));
        assertEquals(List.of("сепія", "негатив"), copy.effects());
        assertEquals(60, copy.getOpacity());
        assertFalse(copy.isVisible());
    }

    @Test
    void changingCopyDoesNotAffectOriginal() {
        RasterLayer original = new RasterLayer("Фон", 4, 4, 0xFFFFFFFF);
        original.setPixel(1, 1, 0xFF112233);
        RasterLayer copy = original.clone();
        copy.setPixel(1, 1, 0xFF000000);
        assertEquals(0xFF112233, original.getPixel(1, 1));
        assertEquals(0xFF000000, copy.getPixel(1, 1));
    }

    @Test
    void effectOfCopyDoesNotAffectOriginal() {
        RasterLayer original = new RasterLayer("Фон", 2, 2, 0xFF3C78C8);
        RasterLayer copy = original.clone();
        copy.applyEffect("негатив", NegativeEffect::new);
        assertEquals(0xFF3C78C8, original.getPixel(0, 0));
        assertEquals(List.of(), original.effects());
        assertEquals(List.of("негатив"), copy.effects());
    }

    @Test
    void textLayerCloneKeepsText() {
        TextLayer original = new TextLayer("Підпис", 100, 20, "Привіт");
        TextLayer copy = original.clone();
        assertEquals("Підпис (копія)", copy.getName());
        assertEquals("Привіт", copy.getText());
        assertNotSame(original, copy);
    }
}
