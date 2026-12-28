package com.gdxstudio.plugin.map;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.fileChooser.FileChooserFactory;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/** Abre el editor de diálogos sobre un fichero JSON del proyecto. */
public final class EditDialogsAction extends AnAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;
        var descriptor = FileChooserDescriptorFactory.createSingleFileDescriptor("json");
        var dialog = FileChooserFactory.getInstance().createFileChooser(descriptor, project, null);
        com.intellij.openapi.vfs.VirtualFile[] files = dialog.choose(project);
        if (files.length == 0) return;
        new DialogEditorDialog(project, Path.of(files[0].getPath())).show();
    }
}
