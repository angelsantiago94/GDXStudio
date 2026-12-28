package com.gdxstudio.plugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.function.Supplier;

/** Capturas en lote (C4): PNG de cada pantalla por resolución e idioma. */
public final class BatchCapturesAction extends AnAction {
    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null || project.getBasePath() == null) return;
        String dir = Messages.showInputDialog(project,
                "Carpeta de salida (relativa al proyecto):", "Capturas en lote", null);
        if (dir == null || dir.isBlank()) return;
        Path root = Path.of(project.getBasePath());
        new Thread(() -> {
            try {
                BatchCaptures.run(root.resolve("assets/ui"), root.resolve(dir.trim()),
                        message -> System.out.println(message));
                SwingUtilities.invokeLater(() -> Messages.showInfoMessage(project,
                        "Capturas generadas en " + dir, "GdxStudio"));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() ->
                        Messages.showErrorDialog(project, ex.getMessage(), "Capturas en lote"));
            }
        }, "batch-captures").start();
    }
}
