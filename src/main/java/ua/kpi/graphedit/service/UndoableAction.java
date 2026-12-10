package ua.kpi.graphedit.service;

public interface UndoableAction {
    String code();

    String description();

    void undo();

    void redo();

    default UndoableAction merge(UndoableAction next) { return null; }
}
