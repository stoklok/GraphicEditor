package ua.kpi.graphedit.ui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.service.DrawingService;
import ua.kpi.graphedit.service.LayerService;
import ua.kpi.graphedit.service.ProjectService;
import ua.kpi.graphedit.service.StorageService;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.style.StyleFactory;

import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CanvasViewTest {

    private static final int RED = 0xFFFF0000;
    private static final int WHITE = 0xFFFFFFFF;

    private ProjectService projects;
    private LayerService layers;
    private DrawingService drawing;
    private EventBus bus;
    private CanvasView canvas;
    private List<Object> errors;

    @BeforeEach
    void setUp() {
        bus = new EventBus();
        projects = new ProjectService(new StorageService(null, bus), bus);
        layers = new LayerService(projects, bus);
        drawing = new DrawingService(layers, new StyleFactory());
        canvas = new CanvasView(projects, layers, drawing, bus);
        canvas.setSize(400, 300);
        errors = new ArrayList<>();
        bus.subscribe("error", errors::add);
        projects.createProject("P", 20, 20, "#FFFFFF");
        drawing.setColor(RED);
        drawing.setLineWidth(1);
        canvas.setZoom(10);
    }

    private void mouse(int id, Point screen) {
        canvas.dispatchEvent(new MouseEvent(canvas, id, 0, 0, screen.x, screen.y, 1, false, MouseEvent.BUTTON1));
    }

    private Point at(int x, int y) {
        Point p = canvas.canvasToScreen(x, y);
        return new Point(p.x + 5, p.y + 5);
    }

    private int px(int x, int y) {
        return layers.active().getPixel(x, y);
    }

    @Test
    void coordinatesConvertBothWays() {
        Point screen = canvas.canvasToScreen(3, 4);
        assertEquals(new Point(3, 4), canvas.screenToCanvas(new Point(screen.x + 9, screen.y + 9)));
        assertEquals(new Point(3, 4), canvas.screenToCanvas(screen));
    }

    @Test
    void imageIsCentredWhenSmallerThanView() {
        assertEquals(100, canvas.canvasToScreen(0, 0).x);
        assertEquals(50, canvas.canvasToScreen(0, 0).y);
    }

    @Test
    void lineToolDrawsBetweenPressAndRelease() {
        canvas.setTool(DrawingService.LINE);
        mouse(MouseEvent.MOUSE_PRESSED, at(2, 3));
        mouse(MouseEvent.MOUSE_DRAGGED, at(5, 3));
        mouse(MouseEvent.MOUSE_RELEASED, at(8, 3));
        assertEquals(RED, px(2, 3));
        assertEquals(RED, px(8, 3));
        assertEquals(WHITE, px(9, 3));
        assertTrue(errors.isEmpty());
    }

    @Test
    void pencilFollowsDragAndIsOneUndoStep() {
        canvas.setTool(DrawingService.PENCIL);
        mouse(MouseEvent.MOUSE_PRESSED, at(1, 1));
        mouse(MouseEvent.MOUSE_DRAGGED, at(4, 1));
        mouse(MouseEvent.MOUSE_DRAGGED, at(4, 4));
        mouse(MouseEvent.MOUSE_RELEASED, at(4, 4));
        assertEquals(RED, px(3, 1));
        assertEquals(RED, px(4, 3));
        drawing.undo();
        assertFalse(drawing.canUndo());
        assertEquals(WHITE, px(3, 1));
    }

    @Test
    void singleClickWithPencilLeavesADot() {
        canvas.setTool(DrawingService.PENCIL);
        mouse(MouseEvent.MOUSE_PRESSED, at(6, 6));
        mouse(MouseEvent.MOUSE_RELEASED, at(6, 6));
        assertEquals(RED, px(6, 6));
    }

    @Test
    void releaseOutsideCanvasStillDrawsClippedShape() {
        canvas.setTool(DrawingService.LINE);
        mouse(MouseEvent.MOUSE_PRESSED, at(10, 10));
        mouse(MouseEvent.MOUSE_RELEASED, canvas.canvasToScreen(40, 10));
        assertEquals(RED, px(19, 10));
        assertTrue(errors.isEmpty());
    }

    @Test
    void lockedLayerPublishesErrorInsteadOfThrowing() {
        layers.setLocked(0, true);
        canvas.setTool(DrawingService.LINE);
        mouse(MouseEvent.MOUSE_PRESSED, at(1, 1));
        mouse(MouseEvent.MOUSE_RELEASED, at(5, 5));
        assertEquals(1, errors.size());
        assertEquals("Шар «Фон» заблоковано від редагування", errors.get(0));
        assertEquals(WHITE, px(1, 1));
    }

    @Test
    void noProjectMeansNoDrawing() {
        projects.close();
        mouse(MouseEvent.MOUSE_PRESSED, new Point(50, 50));
        mouse(MouseEvent.MOUSE_RELEASED, new Point(60, 60));
        assertTrue(errors.isEmpty());
    }

    @Test
    void paintedImageShowsLayerPixelsAtZoom() {
        drawing.draw(DrawingService.LINE, 2, 2, 2, 2);
        BufferedImage shot = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
        canvas.paint(shot.createGraphics());
        Point p = at(2, 2);
        assertEquals(RED, shot.getRGB(p.x, p.y));
        Point white = at(3, 2);
        assertEquals(WHITE, shot.getRGB(white.x, white.y));
    }

    @Test
    void hiddenLayerIsNotPainted() {
        layers.setVisible(0, false);
        BufferedImage shot = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
        canvas.paint(shot.createGraphics());
        Point p = at(2, 2);
        assertNotEquals(WHITE, shot.getRGB(p.x, p.y));
    }

    @Test
    void zoomIsLimited() {
        canvas.setZoom(1000);
        assertEquals(32, canvas.getZoom());
        canvas.setZoom(0.0001);
        assertEquals(0.1, canvas.getZoom(), 1e-9);
    }

    @Test
    void openingProjectResetsZoom() {
        projects.createProject("Q", 10, 10, "#000000");
        assertEquals(1.0, canvas.getZoom());
    }
}
