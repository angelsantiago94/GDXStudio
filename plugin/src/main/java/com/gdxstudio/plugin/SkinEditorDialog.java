package com.gdxstudio.plugin;

import com.gdxstudio.runtime.SkinOverride;
import com.intellij.openapi.ui.Messages;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** Edición básica de la skin de vista previa (E5): escribe skin.json. */
public final class SkinEditorDialog extends JDialog {
    public SkinEditorDialog(Window owner, Path uiFile) {
        super(owner, "Skin de vista previa", ModalityType.APPLICATION_MODAL);
        setLayout(new BorderLayout());
        // assets/ui/<pantalla>.ui.json -> assets/gdxstudio/skin.json
        Path skinPath = uiFile.getParent().getParent().resolve("gdxstudio/skin.json");
        SkinOverride current = new SkinOverride();
        try {
            if (Files.exists(skinPath)) current = SkinOverride.fromJson(Files.readString(skinPath));
        } catch (Exception ignored) {
            // Se parte de los valores por defecto.
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JTextField fontColor = colorField(current.fontColor);
        JTextField buttonUp = colorField(current.buttonUp);
        JTextField buttonDown = colorField(current.buttonDown);
        JTextField fontSize = new JTextField(Integer.toString(current.fontSize));
        form.add(new JLabel("Color de texto (#rrggbb)")); form.add(fontColor);
        form.add(new JLabel("Botón normal")); form.add(buttonUp);
        form.add(new JLabel("Botón pulsado")); form.add(buttonDown);
        form.add(new JLabel("Tamaño de fuente")); form.add(fontSize);
        add(form, BorderLayout.CENTER);
        JButton save = new JButton("Guardar");
        save.addActionListener(e -> {
            SkinOverride override = new SkinOverride();
            override.fontColor = fontColor.getText().trim();
            override.buttonUp = buttonUp.getText().trim();
            override.buttonDown = buttonDown.getText().trim();
            try {
                override.fontSize = Integer.parseInt(fontSize.getText().trim());
                SkinOverride.fromHex(override.fontColor);
                SkinOverride.fromHex(override.buttonUp);
                SkinOverride.fromHex(override.buttonDown);
            } catch (Exception ex) {
                Messages.showErrorDialog(this, ex.getMessage(), "Skin inválida");
                return;
            }
            try {
                Files.createDirectories(skinPath.getParent());
                Files.writeString(skinPath, override.toJson());
                dispose();
            } catch (Exception ex) {
                Messages.showErrorDialog(this, ex.getMessage(), "No se pudo guardar la skin");
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(save);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private static JTextField colorField(String value) {
        JTextField field = new JTextField(value);
        field.setColumns(10);
        return field;
    }
}
