package com.gdxstudio.plugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;

/** Crea un fichero desde las plantillas de ApplicationListener, Screen o actor (RF-25). */
public final class NewTemplateAction extends AnAction {
    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null || project.getBasePath() == null) return;
        JDialog dialog = new JDialog((Frame) null, "Nueva plantilla", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        JComboBox<TemplateLibrary.Kind> kindBox = new JComboBox<>(TemplateLibrary.Kind.values());
        JTextField packageField = new JTextField("com.example.mijuego");
        JTextField classField = new JTextField("MenuScreen");
        form.add(new JLabel("Tipo:")); form.add(kindBox);
        form.add(new JLabel("Paquete:")); form.add(packageField);
        form.add(new JLabel("Clase:")); form.add(classField);
        dialog.add(new JScrollPane(form), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancelar");
        cancel.addActionListener(ev -> dialog.dispose());
        JButton create = new JButton("Crear");
        create.addActionListener(ev -> {
            dialog.dispose();
            try {
                Path file = TemplateLibrary.create(Path.of(project.getBasePath()),
                        (TemplateLibrary.Kind) kindBox.getSelectedItem(),
                        packageField.getText().trim(), classField.getText().trim());
                Messages.showInfoMessage(project, "Plantilla creada: " + file, "GdxStudio");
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
}
