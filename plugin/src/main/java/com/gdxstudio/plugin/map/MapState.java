package com.gdxstudio.plugin.map;

import org.w3c.dom.Element;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Pila de deshacer/rehacer de ediciones de tiles sobre un TmxDocument. */
public final class MapState {
    public record Change(Element layer, int x, int y, int oldGid, int newGid) {}

    private final TmxDocument document;
    private final Deque<List<Change>> undoStack = new ArrayDeque<>();
    private final Deque<List<Change>> redoStack = new ArrayDeque<>();
    private boolean dirty;
    private long version;

    public long version() {
        return version;
    }

    public MapState(TmxDocument document) {
        this.document = document;
    }

    public TmxDocument document() {
        return document;
    }

    public boolean isDirty() {
        return dirty;
    }

    /** Aplica una edición (ya calculada) y la registra para deshacer. */
    public void apply(List<Change> changes) {
        if (changes.isEmpty()) return;
        for (Change change : changes)
            document.setTile(change.layer(), change.x(), change.y(), change.newGid());
        undoStack.push(List.copyOf(changes));
        version++;
        redoStack.clear();
        dirty = true;
    }

    public void undo() {
        if (undoStack.isEmpty()) return;
        List<Change> changes = undoStack.pop();
        for (int i = changes.size() - 1; i >= 0; i--) {
            Change change = changes.get(i);
            document.setTile(change.layer(), change.x(), change.y(), change.oldGid());
        }
        redoStack.push(changes);
        version++;
        dirty = true;
    }

    public void redo() {
        if (redoStack.isEmpty()) return;
        List<Change> changes = redoStack.pop();
        for (Change change : changes)
            document.setTile(change.layer(), change.x(), change.y(), change.newGid());
        undoStack.push(changes);
        version++;
        dirty = true;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void markSaved() {
        dirty = false;
    }
}
