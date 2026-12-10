package ua.kpi.graphedit.service;

import ua.kpi.graphedit.model.JournalEntry;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.IService;

import java.time.Instant;
import java.util.Optional;

public class HistoryService implements IService {
    private final ProjectService projects;
    private final EventBus bus;
    private final HistoryManager<UndoableAction> history = new HistoryManager<>();

    public HistoryService(ProjectService projects, EventBus bus) {
        this.projects = projects;
        this.bus = bus;
        bus.subscribe("project.opened", p -> clear());
        bus.subscribe("project.closed", p -> clear());
    }

    @Override public String name() { return "HistoryService"; }
    @Override public void start() { }
    @Override public void stop() { }

    public void record(UndoableAction action) {
        Optional<UndoableAction> top = history.peekUndo();
        UndoableAction merged = top.map(t -> t.merge(action)).orElse(null);
        if (merged != null) {
            history.replaceTop(merged);
            return;
        }
        history.push(action);
        journal(action.code(), action.description());
    }

    public boolean undo() {
        Optional<UndoableAction> action = history.undo();
        action.ifPresent(a -> {
            a.undo();
            journal("UNDO", "Скасовано: " + a.description());
            changed();
        });
        return action.isPresent();
    }

    public boolean redo() {
        Optional<UndoableAction> action = history.redo();
        action.ifPresent(a -> {
            a.redo();
            journal("REDO", "Повторено: " + a.description());
            changed();
        });
        return action.isPresent();
    }

    public boolean canUndo() { return history.canUndo(); }
    public boolean canRedo() { return history.canRedo(); }

    public String undoDescription() { return history.peekUndo().map(UndoableAction::description).orElse(""); }

    public String redoDescription() { return history.peekRedo().map(UndoableAction::description).orElse(""); }

    public void clear() { history.clear(); }

    private void journal(String code, String description) {
        if (projects.hasCurrent()) {
            Project p = projects.requireCurrent();
            p.addJournalEntry(new JournalEntry(code, description, Instant.now().toString()));
        }
    }

    private void changed() {
        if (projects.hasCurrent()) {
            bus.publish("layer.changed", projects.requireCurrent().getName());
        }
    }
}
