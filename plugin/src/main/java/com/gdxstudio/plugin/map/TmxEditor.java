package com.gdxstudio.plugin.map;

import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorState;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.UserDataHolderBase;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.nio.file.Path;

/** Editor de ficheros .tmx en el FileEditor de IDEA. */
public final class TmxEditor extends UserDataHolderBase implements FileEditor {
    private final Project project;
    private final VirtualFile file;
    private JPanel panel;

    public TmxEditor(Project project, VirtualFile file) {
        this.project = project;
        this.file = file;
        try {
            panel = new TmxEditorPanel(Path.of(file.getPath()));
        } catch (Exception e) {
            panel = new JPanel();
            panel.add(new JLabel("No se pudo abrir el mapa: " + e.getMessage()));
        }
    }

    @Override public @NotNull JComponent getComponent() { return panel; }

    @Override public @Nullable JComponent getPreferredFocusedComponent() { return panel; }

    @Override public @NotNull String getName() { return "Mapa"; }

    @Override public void setState(@NotNull FileEditorState state) {}

    @Override public boolean isModified() { return false; }

    @Override public boolean isValid() { return true; }

    @Override public void addPropertyChangeListener(@NotNull java.beans.PropertyChangeListener listener) {}

    @Override public void removePropertyChangeListener(@NotNull java.beans.PropertyChangeListener listener) {}

    @Override public void dispose() {}

    @Override public @NotNull VirtualFile getFile() { return file; }
}
