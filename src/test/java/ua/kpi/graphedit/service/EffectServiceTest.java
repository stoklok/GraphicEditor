package ua.kpi.graphedit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.model.LayerLockedException;
import ua.kpi.graphedit.soa.EventBus;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EffectServiceTest {

    private LayerService layers;
    private EffectService effects;
    private List<Object> changes;

    @BeforeEach
    void setUp() {
        EventBus bus = new EventBus();
        ProjectService projects = new ProjectService(new StorageService(null, bus), bus);
        layers = new LayerService(projects, bus);
        effects = new EffectService(layers);
        projects.createProject("P", 4, 4, "#3C78C8");
        changes = new ArrayList<>();
        bus.subscribe("layer.changed", changes::add);
    }

    private int px() {
        return layers.active().getPixel(1, 1);
    }

    @Test
    void sepiaChangesVisiblePixel() {
        effects.apply(EffectType.SEPIA);
        assertEquals(0xFF99886A, px());
        assertEquals(List.of("SEPIA"), effects.applied());
        assertEquals(1, changes.size());
    }

    @Test
    void effectsAreAppliedInOrder() {
        effects.apply(EffectType.SEPIA);
        effects.apply(EffectType.NEGATIVE);
        assertEquals(0xFF667795, px());
        assertEquals(List.of("SEPIA", "NEGATIVE"), effects.applied());
    }

    @Test
    void clearRestoresOriginalColour() {
        effects.apply(EffectType.GRAYSCALE);
        effects.clear();
        assertEquals(0xFF3C78C8, px());
        assertTrue(effects.applied().isEmpty());
    }

    @Test
    void lockedLayerRejectsEffects() {
        layers.setLocked(0, true);
        assertThrows(LayerLockedException.class, () -> effects.apply(EffectType.BLUR));
        assertThrows(LayerLockedException.class, effects::clear);
        assertEquals(0xFF3C78C8, px());
    }

    @Test
    void textLayerRejectsEffects() {
        layers.addText("Підпис", "Привіт");
        assertThrows(IllegalStateException.class, () -> effects.apply(EffectType.SEPIA));
        assertTrue(effects.applied().isEmpty());
    }

    @Test
    void nullEffectIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> effects.apply(null));
    }

    @Test
    void allFiveEffectsAreAvailable() {
        assertEquals(5, effects.available().size());
    }
}
