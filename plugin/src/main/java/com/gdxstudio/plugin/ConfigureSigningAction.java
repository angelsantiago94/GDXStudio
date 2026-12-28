package com.gdxstudio.plugin;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;

/** Configura la firma de release: contraseñas en PasswordSafe, resto en
 *  local.properties (A2). Nunca escribe secretos en archivos del proyecto. */
public final class ConfigureSigningAction extends AnAction {
    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        if (project == null || project.getBasePath() == null) return;
        JDialog dialog = new JDialog((Frame) null, "Configurar firma de release", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        JTextField keystoreField = new JTextField();
        JTextField aliasField = new JTextField();
        JPasswordField storePasswordField = new JPasswordField();
        JPasswordField keyPasswordField = new JPasswordField();
        form.add(new JLabel("Keystore:")); form.add(keystoreField);
        form.add(new JLabel("Alias:")); form.add(aliasField);
        form.add(new JLabel("Contraseña del almacén:")); form.add(storePasswordField);
        form.add(new JLabel("Contraseña de la clave:")); form.add(keyPasswordField);
        dialog.add(new JScrollPane(form), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancelar");
        cancel.addActionListener(ev -> dialog.dispose());
        JButton save = new JButton("Guardar");
        save.addActionListener(ev -> {
            dialog.dispose();
            try {
                SigningStore.save(Path.of(project.getBasePath()),
                        Path.of(keystoreField.getText().trim()),
                        aliasField.getText().trim(),
                        new String(storePasswordField.getPassword()),
                        new String(keyPasswordField.getPassword()));
                Messages.showInfoMessage(project,
                        "Firma configurada (contraseñas guardadas en el almacén de IDEA)", "GdxStudio");
            } catch (Exception ex) {
                Messages.showErrorDialog(project, ex.getMessage(), "GdxStudio");
            }
        });
        buttons.add(cancel);
        buttons.add(save);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
    }
}
