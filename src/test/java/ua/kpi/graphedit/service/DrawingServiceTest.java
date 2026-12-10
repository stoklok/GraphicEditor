package ua.kpi.graphedit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.model.LayerLockedException;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.style.FillMode;
import ua.kpi.graphedit.style.StyleFactory;

import java.awt.Point;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DrawingServiceTest {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int RED = 0xFFFF0000;

    private ProjectService projects;
    private LayerService layers;
    private StyleFactory styles;
    private DrawingService drawing;

    @BeforeEach
    void setUp() {
        EventBus bus = new EventBus();
        projects = new ProjectService(new StorageService(null, bus), bus);
        layers = new LayerService(projects, bus);
        styles = new StyleFactory();
        drawing = new DrawingService(layers, styles);
        projects.createProject("P", 20, 20, "#FFFFFF");
        drawing.setColor(RED);
        drawing.setFillColor(RED);
        drawing.setLineWidth(1);
    }

    private int px(int x, int y) {
        return layers.active().getPixel(x, y);
    }

    @Test
    void lineColoursItsPixelsOnly() {
        assertTrue(drawing.draw(DrawingService.LINE, 2, 3, 6, 3));
        for (int x = 2; x <= 6; x++) {
            assertEquals(RED, px(x, 3));
        }
        assertEquals(WHITE, px(1, 3));
        assertEquals(WHITE, px(7, 3));
        assertEquals(WHITE, px(4, 4));
    }

    @Test
    void diagonalLineReachesBothEnds() {
        drawing.draw(DrawingService.LINE, 0, 0, 9, 9);
        assertEquals(RED, px(0, 0));
        assertEquals(RED, px(5, 5));
        assertEquals(RED, px(9, 9));
    }

    @Test
    void thickLineCoversNeighbours() {
        drawing.setLineWidth(5);
        drawing.draw(DrawingService.LINE, 5, 10, 14, 10);
        assertEquals(RED, px(9, 8));
        assertEquals(RED, px(9, 12));
        assertEquals(WHITE, px(9, 14));
    }

    @Test
    void rectOutlineLeavesInteriorEmpty() {
        drawing.draw(DrawingService.RECT, 2, 2, 10, 8);
        assertEquals(RED, px(2, 2));
        assertEquals(RED, px(10, 8));
        assertEquals(RED, px(6, 2));
        assertEquals(WHITE, px(6, 5));
    }

    @Test
    void filledRectCoversInterior() {
        drawing.setFill(true);
        drawing.draw(DrawingService.RECT, 10, 8, 2, 2);
        assertEquals(RED, px(6, 5));
        assertEquals(WHITE, px(11, 5));
    }

    @Test
    void filledEllipseCoversCentreButNotCorner() {
        drawing.setFill(true);
        drawing.draw(DrawingService.ELLIPSE, 2, 2, 16, 12);
        assertEquals(RED, px(9, 7));
        assertEquals(WHITE, px(2, 2));
    }

    @Test
    void ellipseOutlineLeavesCentreEmpty() {
        drawing.draw(DrawingService.ELLIPSE, 2, 2, 16, 12);
        assertEquals(WHITE, px(9, 7));
        assertEquals(RED, px(2, 7));
        assertEquals(RED, px(16, 7));
    }

    @Test
    void strokeIsOneHistoryStep() {
        List<Point> points = List.of(new Point(1, 1), new Point(5, 1), new Point(5, 5));
        assertTrue(drawing.stroke(DrawingService.PENCIL, points));
        assertEquals(RED, px(3, 1));
        assertEquals(RED, px(5, 3));
        assertTrue(drawing.undo());
        assertFalse(drawing.canUndo());
        assertEquals(WHITE, px(3, 1));
        assertEquals(WHITE, px(5, 3));
    }

    @Test
    void eraserMakesPixelsTransparent() {
        drawing.setFill(true);
        drawing.draw(DrawingService.RECT, 0, 0, 9, 9);
        drawing.stroke(DrawingService.ERASER, List.of(new Point(2, 2), new Point(6, 2)));
        assertEquals(0, px(4, 2));
        assertEquals(RED, px(4, 4));
    }

    @Test
    void undoAndRedoRestorePixels() {
        drawing.draw(DrawingService.LINE, 0, 0, 5, 0);
        drawing.draw(DrawingService.LINE, 0, 2, 5, 2);
        assertTrue(drawing.undo());
        assertEquals(WHITE, px(3, 2));
        assertEquals(RED, px(3, 0));
        assertTrue(drawing.redo());
        assertEquals(RED, px(3, 2));
        assertFalse(drawing.redo());
    }

    @Test
    void newActionDropsRedo() {
        drawing.draw(DrawingService.LINE, 0, 0, 5, 0);
        drawing.undo();
        assertTrue(drawing.canRedo());
        drawing.draw(DrawingService.LINE, 0, 4, 5, 4);
        assertFalse(drawing.canRedo());
    }

    @Test
    void undoRestoresPixelsUnderPartiallyOverlappingShapes() {
        drawing.setFill(true);
        drawing.draw(DrawingService.RECT, 0, 0, 9, 9);
        drawing.setColor(0xFF0000FF);
        drawing.draw(DrawingService.RECT, 5, 5, 15, 15);
        drawing.undo();
        assertEquals(RED, px(7, 7));
        assertEquals(WHITE, px(12, 12));
    }

    @Test
    void drawingOutsideCanvasDoesNothing() {
        assertFalse(drawing.draw(DrawingService.LINE, 30, 30, 40, 40));
        assertFalse(drawing.canUndo());
    }

    @Test
    void shapePartlyOutsideCanvasIsClipped() {
        assertTrue(drawing.draw(DrawingService.LINE, -5, 5, 5, 5));
        assertEquals(RED, px(0, 5));
        assertEquals(RED, px(5, 5));
    }

    @Test
    void lockedLayerRejectsDrawing() {
        layers.setLocked(0, true);
        drawing.clearHistory();
        assertThrows(LayerLockedException.class, () -> drawing.draw(DrawingService.LINE, 0, 0, 5, 5));
        assertEquals(WHITE, px(0, 0));
        assertFalse(drawing.canUndo());
    }

    @Test
    void textLayerCannotBeDrawnOn() {
        layers.addText("Підпис", "Привіт");
        assertThrows(IllegalStateException.class, () -> drawing.draw(DrawingService.LINE, 0, 0, 5, 5));
    }

    @Test
    void drawsOnActiveLayerOnly() {
        layers.addRaster("Верх");
        drawing.draw(DrawingService.LINE, 0, 0, 5, 0);
        assertEquals(RED, layers.layers().get(1).getPixel(3, 0));
        assertEquals(WHITE, layers.layers().get(0).getPixel(3, 0));
    }

    @Test
    void sameStyleIsSharedBetweenCommands() {
        drawing.draw(DrawingService.LINE, 0, 0, 5, 0);
        drawing.draw(DrawingService.LINE, 0, 2, 5, 2);
        assertSame(drawing.style(), drawing.style());
        assertEquals(1, styles.size());
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> drawing.draw("spray", 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> drawing.setLineWidth(0));
        assertThrows(IllegalArgumentException.class, () -> drawing.stroke(DrawingService.LINE, List.of(new Point(1, 1))));
        assertThrows(IllegalArgumentException.class, () -> drawing.drawText(" ", 0, 0, 12));
        assertThrows(IllegalArgumentException.class, () -> drawing.drawText("A", 0, 0, 2));
    }

    @Test
    void textLeavesColouredPixelsAndCanBeUndone() {
        drawing.setColor(0xFF000000);
        assertTrue(drawing.drawText("Hello", 1, 1, 14));
        boolean found = false;
        for (int y = 0; y < 20 && !found; y++) {
            for (int x = 0; x < 20 && !found; x++) {
                found = px(x, y) != WHITE;
            }
        }
        assertTrue(found);
        drawing.undo();
        for (int y = 0; y < 20; y++) {
            for (int x = 0; x < 20; x++) {
                assertEquals(WHITE, px(x, y));
            }
        }
    }

    @Test
    void overBlendsByAlpha() {
        assertEquals(0xFF112233, DrawingService.over(0xFF112233, 0xFFFFFFFF));
        assertEquals(0xFFFFFFFF, DrawingService.over(0x00112233, 0xFFFFFFFF));
        assertEquals(0, DrawingService.over(0, 0));
    }

    @Test
    void fillOnlyModeHasNoOutline() {
        drawing.setFillColor(0xFF00FF00);
        drawing.setFillMode(FillMode.FILL);
        drawing.draw(DrawingService.RECT, 2, 2, 10, 8);
        assertEquals(0xFF00FF00, px(2, 2));
        assertEquals(0xFF00FF00, px(6, 5));
    }

    @Test
    void bothModeUsesSeparateColours() {
        drawing.setFillColor(0xFF00FF00);
        drawing.setFillMode(FillMode.BOTH);
        drawing.draw(DrawingService.RECT, 2, 2, 12, 12);
        assertEquals(RED, px(2, 5));
        assertEquals(0xFF00FF00, px(6, 6));
    }

    @Test
    void outlineModeLeavesInteriorUntouched() {
        drawing.setFillMode(FillMode.OUTLINE);
        drawing.draw(DrawingService.ELLIPSE, 2, 2, 16, 12);
        assertEquals(WHITE, px(9, 7));
    }

    @Test
    void ellipseFillOnlyAndBoth() {
        drawing.setFillColor(0xFF0000FF);
        drawing.setFillMode(FillMode.BOTH);
        drawing.draw(DrawingService.ELLIPSE, 2, 2, 16, 12);
        assertEquals(0xFF0000FF, px(9, 7));
        assertEquals(RED, px(2, 7));
    }

    @Test
    void fillAreaReplacesConnectedRegionOnly() {
        drawing.draw(DrawingService.LINE, 10, 0, 10, 19);
        drawing.setFillColor(0xFF00FF00);
        assertTrue(drawing.fillArea(2, 2));
        assertEquals(0xFF00FF00, px(0, 0));
        assertEquals(0xFF00FF00, px(9, 19));
        assertEquals(RED, px(10, 5));
        assertEquals(WHITE, px(15, 5));
    }

    @Test
    void fillAreaIsOneUndoStep() {
        drawing.setFillColor(0xFF00FF00);
        assertTrue(drawing.fillArea(5, 5));
        assertEquals(0xFF00FF00, px(19, 19));
        assertTrue(drawing.undo());
        assertEquals(WHITE, px(19, 19));
        assertEquals(WHITE, px(5, 5));
        assertTrue(drawing.redo());
        assertEquals(0xFF00FF00, px(5, 5));
    }

    @Test
    void fillAreaWithSameColourOrOutsideDoesNothing() {
        drawing.setFillColor(WHITE);
        assertFalse(drawing.fillArea(3, 3));
        drawing.setFillColor(RED);
        assertFalse(drawing.fillArea(-1, 3));
        assertFalse(drawing.fillArea(3, 20));
        assertFalse(drawing.canUndo());
    }

    @Test
    void fillAreaDoesNotLeakDiagonally() {
        drawing.draw(DrawingService.LINE, 0, 19, 19, 0);
        drawing.setFillColor(0xFF00FF00);
        drawing.fillArea(0, 0);
        assertEquals(0xFF00FF00, px(2, 2));
        assertEquals(WHITE, px(18, 18));
    }

    @Test
    void fillAreaRespectsLock() {
        layers.setLocked(0, true);
        drawing.setFillColor(0xFF00FF00);
        assertThrows(LayerLockedException.class, () -> drawing.fillArea(1, 1));
    }
}
