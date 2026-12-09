package ua.kpi.graphedit.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTest {

    @Test
    void rejectsInvalidCanvasSize() {
        assertThrows(IllegalArgumentException.class, () -> new Project("P", 0, 100, "#FFFFFF"));
        assertThrows(IllegalArgumentException.class, () -> new Project("P", 100, 8001, "#FFFFFF"));
        Project border = new Project("P", 8000, 1, "#FFFFFF");
        assertEquals(8000, border.getWidth());
        assertEquals(1, border.getHeight());
    }

    @Test
    void movesLayersInStack() {
        Project p = new Project("P", 10, 10, "#FFFFFF");
        p.addLayer(new RasterLayer("A", 10, 10, 0));
        p.addLayer(new RasterLayer("B", 10, 10, 0));
        p.moveLayer(0, 1);
        assertEquals("B", p.getLayers().get(0).getName());
        assertEquals("A", p.getLayers().get(1).getName());
    }

    @Test
    void layerListIsReadOnly() {
        Project p = new Project("P", 10, 10, "#FFFFFF");
        assertThrows(UnsupportedOperationException.class,
                () -> p.getLayers().add(new RasterLayer("A", 10, 10, 0)));
    }
}
