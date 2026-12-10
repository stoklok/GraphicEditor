package ua.kpi.graphedit.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

public class HistoryManager<T> {
    public static final int DEFAULT_LIMIT = 100;

    private final Deque<T> undoStack = new ArrayDeque<>();
    private final Deque<T> redoStack = new ArrayDeque<>();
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

    public void push(T command) {
        undoStack.push(command);
        redoStack.clear();
        if (undoStack.size() > limit) {
            undoStack.removeLast();
        }
    }

    public Optional<T> undo() {
        if (undoStack.isEmpty()) {
            return Optional.empty();
        }
        T command = undoStack.pop();
        redoStack.push(command);
        return Optional.of(command);
    }

    public Optional<T> redo() {
        if (redoStack.isEmpty()) {
            return Optional.empty();
        }
        T command = redoStack.pop();
        undoStack.push(command);
        return Optional.of(command);
    }

    public Optional<T> peekUndo() { return Optional.ofNullable(undoStack.peek()); }

    public Optional<T> peekRedo() { return Optional.ofNullable(redoStack.peek()); }

    public void replaceTop(T command) {
        undoStack.pop();
        undoStack.push(command);
        redoStack.clear();
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }
    public int size() { return undoStack.size(); }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
