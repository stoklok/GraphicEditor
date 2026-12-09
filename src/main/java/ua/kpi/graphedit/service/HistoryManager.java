package ua.kpi.graphedit.service;

import ua.kpi.graphedit.style.DrawCommand;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

public class HistoryManager {
    public static final int DEFAULT_LIMIT = 100;

    private final Deque<DrawCommand> undoStack = new ArrayDeque<>();
    private final Deque<DrawCommand> redoStack = new ArrayDeque<>();
    private final int limit;

    public HistoryManager() {
        this(DEFAULT_LIMIT);
    }

    public HistoryManager(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("Обмеження історії має бути додатним");
        }
        this.limit = limit;
    }

    public void push(DrawCommand command) {
        undoStack.push(command);
        redoStack.clear();
        if (undoStack.size() > limit) {
            undoStack.removeLast();
        }
    }

    public Optional<DrawCommand> undo() {
        if (undoStack.isEmpty()) {
            return Optional.empty();
        }
        DrawCommand command = undoStack.pop();
        redoStack.push(command);
        return Optional.of(command);
    }

    public Optional<DrawCommand> redo() {
        if (redoStack.isEmpty()) {
            return Optional.empty();
        }
        DrawCommand command = redoStack.pop();
        undoStack.push(command);
        return Optional.of(command);
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }
    public int size() { return undoStack.size(); }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
