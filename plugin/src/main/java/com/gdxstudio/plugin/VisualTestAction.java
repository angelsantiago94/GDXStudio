package com.gdxstudio.plugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Pruebas visuales (D3): genera capturas y las compara con una carpeta de
 *  referencias, avisando de las diferencias superiores al umbral. */
public final class VisualTestAction extends AnAction {
    private static final double THRESHOLD = 0.01; // 1% de píxeles distintos

    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null || project.getBasePath() == null) return;
        String referenceDir = Messages.showInputDialog(project,
                "Carpeta de referencias (relativa al proyecto):", "Pruebas visuales", null);
        if (referenceDir == null || referenceDir.isBlank()) return;
        Path root = Path.of(project.getBasePath());
        Path reference = root.resolve(referenceDir.trim());
        new Thread(() -> {
            try {
                Path temp = Files.createTempDirectory("gdxstudio-visual");
                BatchCaptures.run(root.resolve("assets/ui"), temp, message -> { });
                List<String> failures = new ArrayList<>();
                List<Path> actuals;
                try (Stream<Path> stream = Files.list(temp)) {
                    actuals = stream.filter(p -> p.getFileName().toString().endsWith(".png")).toList();
                }
                for (Path actual : actuals) {
                    Path ref = reference.resolve(actual.getFileName().toString());
                    if (!Files.isRegularFile(ref)) {
                        failures.add(actual.getFileName() + ": sin referencia");
                        continue;
                    }
                    VisualDiff.Result result = VisualDiff.compare(actual, ref);
                    if (!result.matches(THRESHOLD))
                        failures.add(actual.getFileName() + ": " + result.differingPixels()
                                + " píxeles distintos (" + String.format("%.2f", result.fraction() * 100) + "%)");
                }
                if (failures.isEmpty()) {
                    SwingUtilities.invokeLater(() -> Messages.showInfoMessage(project,
                            "Todas las capturas coinciden con la referencia.", "Pruebas visuales"));
                } else {
                    SwingUtilities.invokeLater(() -> Messages.showErrorDialog(project,
                            String.join("\n", failures), "Pruebas visuales"));
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() ->
                        Messages.showErrorDialog(project, ex.getMessage(), "Pruebas visuales"));
            }
        }, "visual-tests").start();
    }
}
