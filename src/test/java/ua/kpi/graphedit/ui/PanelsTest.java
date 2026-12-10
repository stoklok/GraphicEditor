package ua.kpi.graphedit.ui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.service.DrawingService;
import ua.kpi.graphedit.service.LayerService;
import ua.kpi.graphedit.service.ProjectService;
import ua.kpi.graphedit.service.StorageService;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.style.StyleFactory;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PanelsTest {

    private ProjectService projects;
    private LayerService layers;
    private DrawingService drawing;
    private CanvasView canvas;
    private LayerPanel layerPanel;
    private ToolPanel toolPanel;
    private ColorPalette palette;
    private List<Object> errors;

    @BeforeEach
    void setUp() {
        EventBus bus = new EventBus();
        projects = new ProjectService(new StorageService(null, bus), bus);
        layers = new LayerService(projects, bus);
        drawing = new DrawingService(layers, new StyleFactory());
        canvas = new CanvasView(projects, layers, drawing, bus);
        layerPanel = new LayerPanel(layers, projects, bus);
        toolPanel = new ToolPanel(canvas, drawing);
        palette = new ColorPalette(drawing);
        errors = new ArrayList<>();
        bus.subscribe("error", errors::add);
        projects.createProject("P", 10, 10, "#FFFFFF");
    }

    @Test
    void layerListShowsTopLayerFirst() {
        layerPanel.addRaster();
        layerPanel.addRaster();
        assertEquals(List.of("Шар 3", "Шар 2", "Фон"), layerPanel.shownNames());
    }

    @Test
    void emptyPanelWhenNoProject() {
        projects.close();
        assertTrue(layerPanel.shownNames().isEmpty());
    }

    @Test
    void duplicateAndDeleteChangeTheStack() {
        layerPanel.duplicate();
        assertEquals(List.of("Фон (копія)", "Фон"), layerPanel.shownNames());
        layerPanel.delete();
        assertEquals(List.of("Фон"), layerPanel.shownNames());
    }

    @Test
    void lastLayerDeletionReportsError() {
        layerPanel.delete();
        assertEquals(List.of("Фон"), layerPanel.shownNames());
        assertEquals(1, errors.size());
    }

    @Test
    void moveUpAndDownReorderLayers() {
        layerPanel.addRaster();
        layerPanel.move(-1);
        assertEquals(List.of("Фон", "Шар 2"), layerPanel.shownNames());
        layerPanel.move(1);
        assertEquals(List.of("Шар 2", "Фон"), layerPanel.shownNames());
        layerPanel.move(1);
        assertEquals(List.of("Шар 2", "Фон"), layerPanel.shownNames());
        assertTrue(errors.isEmpty());
    }

    @Test
    void pencilIsSelectedByDefault() {
        assertEquals(DrawingService.PENCIL, toolPanel.selectedTool());
        assertEquals(DrawingService.PENCIL, canvas.getTool());
    }

    @Test
    void selectingToolSwitchesCanvasMode() {
        toolPanel.select(DrawingService.ELLIPSE);
        assertEquals(DrawingService.ELLIPSE, canvas.getTool());
        assertThrows(IllegalArgumentException.class, () -> toolPanel.select("spray"));
    }

    @Test
    void hotkeysSelectTools() {
        javax.swing.JPanel target = new javax.swing.JPanel();
        toolPanel.installHotkeys(target);
        javax.swing.InputMap inputs = target.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        Object id = inputs.get(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_L, 0));
        assertNotNull(id);
        target.getActionMap().get(id).actionPerformed(null);
        assertEquals(DrawingService.LINE, canvas.getTool());
        Object ellipse = inputs.get(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_O, 0));
        target.getActionMap().get(ellipse).actionPerformed(null);
        assertEquals(DrawingService.ELLIPSE, canvas.getTool());
    }

    @Test
    void fillAndPipetteHaveHotkeysAndButtons() {
        javax.swing.JPanel target = new javax.swing.JPanel();
        toolPanel.installHotkeys(target);
        javax.swing.InputMap inputs = target.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        target.getActionMap().get(inputs.get(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F, 0)))
                .actionPerformed(null);
        assertEquals(DrawingService.FILL, canvas.getTool());
        target.getActionMap().get(inputs.get(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_I, 0)))
                .actionPerformed(null);
        assertEquals(DrawingService.PIPETTE, canvas.getTool());
    }

    @Test
    void paletteTargetSwitchesBetweenOutlineAndFillColour() {
        palette.pick(0x112233);
        assertEquals(0xFF112233, drawing.style().color());
        palette.pickArgb(0xFF445566);
        assertEquals(0xFF445566, drawing.style().color());
        palette.pickArgb(0x00FFFFFF);
        assertEquals(0xFF445566, drawing.style().color());
        assertEquals(0x445566, palette.currentRgb());
    }

    @Test
    void pickingColourSetsOpaqueDrawingColour() {
        palette.pick(0x3C78C8);
        assertEquals(0xFF3C78C8, drawing.style().color());
        assertEquals(0x3C78C8, palette.currentRgb());
    }

    @Test
    void paletteStartsWithCurrentDrawingColour() {
        assertEquals(0x000000, palette.currentRgb());
    }
}
