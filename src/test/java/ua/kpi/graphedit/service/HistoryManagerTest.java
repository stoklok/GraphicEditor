package ua.kpi.graphedit.service;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.style.DrawCommand;
import ua.kpi.graphedit.style.DrawStyle;

import static org.junit.jupiter.api.Assertions.*;

class HistoryManagerTest {

    private static final DrawStyle STYLE = new DrawStyle(0xFF000000, 1, false, "SansSerif");

    private static DrawCommand cmd(int n) {
        return new DrawCommand("line", n, n, n + 1, n + 1, STYLE);
    }

    @Test
    void undoAndRedoReturnCommandsInOrder() {
        HistoryManager<DrawCommand> h = new HistoryManager<>();
        h.push(cmd(1));
        h.push(cmd(2));
        assertEquals(cmd(2), h.undo().orElseThrow());
        assertEquals(cmd(1), h.undo().orElseThrow());
        assertEquals(cmd(1), h.redo().orElseThrow());
        assertEquals(cmd(2), h.redo().orElseThrow());
    }

    @Test
    void emptyHistoryGivesNothing() {
        HistoryManager<DrawCommand> h = new HistoryManager<>();
        assertTrue(h.undo().isEmpty());
        assertTrue(h.redo().isEmpty());
        assertFalse(h.canUndo());
        assertFalse(h.canRedo());
    }

    @Test
    void pushClearsRedo() {
        HistoryManager<DrawCommand> h = new HistoryManager<>();
        h.push(cmd(1));
        h.undo();
        assertTrue(h.canRedo());
        h.push(cmd(2));
        assertFalse(h.canRedo());
    }

    @Test
    void oldestCommandsAreDroppedAboveLimit() {
        HistoryManager<DrawCommand> h = new HistoryManager<>(2);
        h.push(cmd(1));
        h.push(cmd(2));
        h.push(cmd(3));
        assertEquals(2, h.size());
        h.undo();
        h.undo();
        assertFalse(h.canUndo());
    }

    @Test
    void clearEmptiesBothStacks() {
        HistoryManager<DrawCommand> h = new HistoryManager<>();
        h.push(cmd(1));
        h.undo();
        h.clear();
        assertFalse(h.canUndo());
        assertFalse(h.canRedo());
    }
}
