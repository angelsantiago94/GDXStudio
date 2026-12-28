package com.gdxstudio.plugin.map;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.fileChooser.FileChooserFactory;
import com.intellij.openapi.fileChooser.FileSaverDescriptor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** Crea un mapa .tmx nuevo y vacío (ortogonal, una capa csv). */
public final class NewMapAction extends AnAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;
        NewMapDialog dialog = new NewMapDialog(project);
        if (!dialog.showAndGet()) return;
        var descriptor = new FileSaverDescriptor("Guardar mapa", "Ficheros TMX", "tmx");
        var saver = FileChooserFactory.getInstance().createSaveFileDialog(descriptor, project);
        var result = saver.save((java.nio.file.Path) null, "mapa.tmx");
        if (result == null) return;
        try {
            int w = dialog.width(), h = dialog.height(), tile = dialog.tileSize();
            StringBuilder data = new StringBuilder();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (x > 0) data.append(',');
                    data.append('0');
                }
                if (y < h - 1) data.append(",\n");
            }
            String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<map version=\"1.10\" tiledversion=\"1.10.2\" orientation=\"orthogonal\""
                    + " renderorder=\"right-down\" width=\"" + w + "\" height=\"" + h
                    + "\" tilewidth=\"" + tile + "\" tileheight=\"" + tile
                    + "\" infinite=\"0\" nextlayerid=\"2\" nextobjectid=\"1\">\n"
                    + "  <layer id=\"1\" name=\"suelo\" width=\"" + w + "\" height=\"" + h
                    + "\" opacity=\"1\">\n"
                    + "    <data encoding=\"csv\">\n" + data + "\n    </data>\n"
                    + "  </layer>\n</map>\n";
            Files.writeString(Path.of(result.getFile().getPath()), xml);
        } catch (Exception ex) {
            Messages.showErrorDialog(project, ex.getMessage(), "No se pudo crear el mapa");
        }
    }

    private static final class NewMapDialog extends DialogWrapper {
        private final JTextField width = new JTextField("20");
        private final JTextField height = new JTextField("15");
        private final JTextField tileSize = new JTextField("32");

        NewMapDialog(Project project) {
            super(project, true);
            setTitle("Nuevo mapa");
            setOKButtonText("Crear");
            init();
        }

        int width() { return Integer.parseInt(width.getText()); }
        int height() { return Integer.parseInt(height.getText()); }
        int tileSize() { return Integer.parseInt(tileSize.getText()); }

        @Override
        protected @Nullable JComponent createCenterPanel() {
            JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Ancho (casillas)")); form.add(width);
            form.add(new JLabel("Alto (casillas)")); form.add(height);
            form.add(new JLabel("Tamaño de tile (px)")); form.add(tileSize);
            return form;
        }
    }
}
