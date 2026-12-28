package com.gdxstudio.plugin.map;

import com.gdxstudio.plugin.GradleTaskAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Prueba el juego desde un punto concreto del mapa (Fase 2): escribe
 * {@code assets/rpg/start.json} y lanza {@code :lwjgl3:run}. El juego RPG
 * lee ese fichero al arrancar (ver plantilla RpgGame).
 */
public final class PlayFromMapAction extends GradleTaskAction {
    public PlayFromMapAction() {
        super(":lwjgl3:run", "Probar desde el mapa");
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;
        StartDialog dialog = new StartDialog(project);
        if (!dialog.showAndGet()) return;
        try {
            Path start = Path.of(project.getBasePath(), "assets", "rpg", "start.json");
            Files.createDirectories(start.getParent());
            Files.writeString(start, "{ \"map\": \"" + dialog.map() + "\", \"x\": "
                    + dialog.x() + ", \"y\": " + dialog.y() + " }");
            super.actionPerformed(e);
        } catch (Exception ex) {
            Messages.showErrorDialog(project, ex.getMessage(), "No se pudo preparar la prueba");
        }
    }

    private static final class StartDialog extends DialogWrapper {
        private final JTextField map = new JTextField("pueblo");
        private final JTextField x = new JTextField("1");
        private final JTextField y = new JTextField("1");

        StartDialog(Project project) {
            super(project, true);
            setTitle("Probar desde un punto del mapa");
            setOKButtonText("Probar");
            init();
        }

        String map() { return map.getText(); }
        int x() { return Integer.parseInt(x.getText()); }
        int y() { return Integer.parseInt(y.getText()); }

        @Override
        protected @Nullable JComponent createCenterPanel() {
            JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Mapa")); form.add(map);
            form.add(new JLabel("Casilla X")); form.add(x);
            form.add(new JLabel("Casilla Y")); form.add(y);
            return form;
        }
    }
}
