package com.gdxstudio.plugin;

import com.intellij.openapi.command.undo.DocumentReference;
import com.intellij.openapi.command.undo.UndoableAction;
import com.intellij.openapi.command.undo.UnexpectedUndoException;

/** Deshacer/rehacer de una edición del editor: restaura snapshots del documento. */
public final class DocumentUndoableAction implements UndoableAction {
    private final EditorState state;
    private final String before;
    private final String after;
    private final String label;

    public DocumentUndoableAction(EditorState state, String before, String after, String label) {
        this.state = state;
        this.before = before;
        this.after = after;
        this.label = label;
    }

    @Override
    public void undo() throws UnexpectedUndoException {
        state.restore(before);
    }

    @Override
    public void redo() throws UnexpectedUndoException {
        state.restore(after);
    }

    @Override
    public DocumentReference[] getAffectedDocuments() {
        return new DocumentReference[0];
    }

    @Override
    public boolean isGlobal() {
        return false;
    }

    @Override
    public String toString() {
        return label;
    }
}
