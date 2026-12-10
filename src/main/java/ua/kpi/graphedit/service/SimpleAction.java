package ua.kpi.graphedit.service;

final class SimpleAction implements UndoableAction {
    private final String code, description, key;
    private final Runnable undo, redo;

    SimpleAction(String code, String description, Runnable undo, Runnable redo) {
        this(code, description, null, undo, redo);
    }

    SimpleAction(String code, String description, String key, Runnable undo, Runnable redo) {
        this.code = code;
        this.description = description;
        this.key = key;
        this.undo = undo;
        this.redo = redo;
    }

    @Override public String code() { return code; }
    @Override public String description() { return description; }
    @Override public void undo() { undo.run(); }
    @Override public void redo() { redo.run(); }

    @Override public UndoableAction merge(UndoableAction next) {
        if (key != null && next instanceof SimpleAction n && key.equals(n.key)) {
            return new SimpleAction(code, n.description, key, undo, n.redo);
        }
        return null;
    }
}
