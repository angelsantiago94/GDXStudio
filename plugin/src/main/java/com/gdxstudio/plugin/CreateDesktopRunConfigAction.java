package com.gdxstudio.plugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/** RF-26: crea una configuración de ejecución de escritorio en
 *  .idea/runConfigurations/Desktop.xml para el lanzador lwjgl3 del proyecto. */
public final class CreateDesktopRunConfigAction extends AnAction {
    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null || project.getBasePath() == null) return;
        Path root = Path.of(project.getBasePath());
        try {
            String mainClass = findLauncher(root);
            if (mainClass == null) {
                Messages.showErrorDialog(project,
                        "No se encontró DesktopLauncher.java en lwjgl3/src/main/java", "GdxStudio");
                return;
            }
            Path target = root.resolve(".idea/runConfigurations/Desktop.xml");
            Files.createDirectories(target.getParent());
            Files.writeString(target, """
                    <component name="ProjectRunConfigurationManager">
                      <configuration default="false" name="Desktop" type="Application" factoryName="Application">
                        <module name="lwjgl3" />
                        <option name="MAIN_CLASS_NAME" value="%s" />
                        <option name="WORKING_DIRECTORY" value="$PROJECT_DIR$/lwjgl3" />
                        <method v="2" />
                      </configuration>
                    </component>
                    """.formatted(mainClass));
            Messages.showInfoMessage(project, "Configuración «Desktop» creada en .idea/runConfigurations", "GdxStudio");
        } catch (IOException ex) {
            Messages.showErrorDialog(project, ex.getMessage(), "GdxStudio");
        }
    }

    private static String findLauncher(Path root) throws IOException {
        Path dir = root.resolve("lwjgl3/src/main/java");
        if (!Files.isDirectory(dir)) return null;
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(p -> p.getFileName().toString().equals("DesktopLauncher.java"))
                    .map(p -> {
                        try {
                            for (String line : Files.readAllLines(p))
                                if (line.startsWith("package ")) return line.substring(8).trim() + ".DesktopLauncher";
                        } catch (IOException ignored) {
                        }
                        return null;
                    })
                    .filter(java.util.Objects::nonNull)
                    .findFirst().orElse(null);
        }
    }
}
