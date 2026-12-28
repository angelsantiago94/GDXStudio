package com.gdxstudio.plugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Ejecuta una tarea Gradle del proyecto en segundo plano (RF-27, RF-28). */
public abstract class GradleTaskAction extends AnAction {
    private final String task;
    private final String successMessage;

    protected GradleTaskAction(String task, String successMessage) {
        this.task = task;
        this.successMessage = successMessage;
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null || project.getBasePath() == null) return;
        Path root = Path.of(project.getBasePath());
        if (!Files.isExecutable(root.resolve("gradlew"))) {
            Messages.showErrorDialog(project, "No se encontró gradlew en " + root, "GdxStudio");
            return;
        }
        Thread worker = new Thread(() -> {
            try {
                ProcessBuilder builder = new ProcessBuilder("./gradlew", task, "--no-daemon")
                        .directory(root.toFile())
                        .redirectErrorStream(true);
                builder.environment().putAll(SigningStore.environment(root));
                Process process = builder.start();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    while (reader.readLine() != null) {
                        // La salida completa queda en el log de Gradle.
                    }
                }
                int exit = process.waitFor();
                if (exit == 0)
                    Messages.showInfoMessage(project, successMessage, "GdxStudio");
                else
                    Messages.showErrorDialog(project,
                            "La tarea " + task + " terminó con código " + exit, "GdxStudio");
            } catch (IOException | InterruptedException ex) {
                Messages.showErrorDialog(project, ex.getMessage(), "GdxStudio");
            }
        }, "GdxStudio-" + task);
        worker.setDaemon(true);
        worker.start();
    }

    public static final class InstallAndroidDebug extends GradleTaskAction {
        public InstallAndroidDebug() {
            super(":android:installDebug", "APK de depuración instalado en el dispositivo");
        }
    }

    public static final class PackageDesktop extends GradleTaskAction {
        public PackageDesktop() {
            super(":lwjgl3:distZip", "Distribución de escritorio generada en lwjgl3/build/distributions");
        }
    }

    public static final class BuildReleaseApk extends GradleTaskAction {
        public BuildReleaseApk() {
            super(":android:assembleRelease", "APK de release generado en android/build/outputs/apk/release");
        }
    }
}
