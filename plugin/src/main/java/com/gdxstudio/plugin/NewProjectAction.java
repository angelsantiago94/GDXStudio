package com.gdxstudio.plugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Asistente «Nuevo proyecto GdxStudio»: nombre, paquete y carpeta destino. */
public final class NewProjectAction extends AnAction {
    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        JDialog dialog = new JDialog((Frame) null, "Nuevo proyecto GdxStudio", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        JTextField nameField = new JTextField("MiJuego");
        JTextField packageField = new JTextField("com.example.mijuego");
        JTextField pathField = new JTextField(Path.of(System.getProperty("user.home"), "MiJuego").toString());
        form.add(new JLabel("Nombre:")); form.add(nameField);
        form.add(new JLabel("Paquete:")); form.add(packageField);
        form.add(new JLabel("Carpeta:")); form.add(pathField);
        dialog.add(new JScrollPane(form), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancelar");
        cancel.addActionListener(ev -> dialog.dispose());
        JButton create = new JButton("Crear");
        create.addActionListener(ev -> {
            dialog.dispose();
            try {
                Path root = Path.of(pathField.getText().trim());
                if (Files.exists(root) && !isEmptyDirectory(root))
                    throw new IOException("La carpeta no está vacía: " + root);
                ProjectGenerator.generate(root, nameField.getText().trim(), packageField.getText().trim());
                Messages.showInfoMessage(project, "Proyecto generado en " + root,
                        "GdxStudio");
            } catch (Exception ex) {
                Messages.showErrorDialog(project, ex.getMessage(), "GdxStudio");
            }
        });
        buttons.add(cancel);
        buttons.add(create);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
    }

    private static boolean isEmptyDirectory(Path path) throws IOException {
        return Files.isDirectory(path) && !Files.list(path).findAny().isPresent();
    }
}
