package com.gdxstudio.plugin.map;

import com.gdxstudio.rpg.DialogScript;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.Component;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Editor de diálogos con opciones y condiciones (Fase 2): escribe JSON. */
public final class DialogEditorDialog extends DialogWrapper {
    private final Path file;
    private final Project project;
    private final JTextField idField = new JTextField();
    private final DefaultListModel<String[]> linesModel = new DefaultListModel<>();
    private final DefaultListModel<String[]> optionsModel = new DefaultListModel<>();

    public DialogEditorDialog(Project project, Path file) {
        super(project, true);
        this.project = project;
        this.file = file;
        setTitle("Editar diálogo");
        setOKButtonText("Guardar");
        try {
            if (Files.exists(file)) {
                DialogScript script = DialogScript.parse(Files.readString(file));
                idField.setText(script.id);
                for (DialogScript.Line line : script.lines)
                    linesModel.addElement(new String[]{line.speaker, line.text});
                for (DialogScript.Option option : script.options)
                    optionsModel.addElement(new String[]{option.label,
                            option.condition == null ? "" : option.condition,
                            option.gotoId == null ? "" : option.gotoId});
            }
        } catch (Exception ignored) {
            // Diálogo nuevo: se parte de vacío.
        }
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JPanel panel = new JPanel(new java.awt.BorderLayout());
        JPanel top = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        top.add(new JLabel("Id:"));
        top.add(idField);
        panel.add(top, java.awt.BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Líneas (locutor | texto)", lineEditor());
        tabs.add("Opciones (etiqueta | condición | destino)", optionEditor());
        panel.add(tabs, java.awt.BorderLayout.CENTER);
        return panel;
    }

    private JComponent lineEditor() {
        JPanel panel = new JPanel(new java.awt.BorderLayout());
        JList<String[]> list = new JList<>(linesModel);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                String[] row = (String[]) value;
                return super.getListCellRendererComponent(l, row[0] + ": " + row[1], index, isSelected, cellHasFocus);
            }
        });
        panel.add(new JScrollPane(list), java.awt.BorderLayout.CENTER);
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        JButton add = new JButton("Añadir línea");
        add.addActionListener(e -> linesModel.addElement(new String[]{"", "@clave"}));
        JButton remove = new JButton("Quitar");
        remove.addActionListener(e -> {
            if (list.getSelectedIndex() >= 0) linesModel.remove(list.getSelectedIndex());
        });
        buttons.add(add);
        buttons.add(remove);
        panel.add(buttons, java.awt.BorderLayout.SOUTH);
        return panel;
    }

    private JComponent optionEditor() {
        JPanel panel = new JPanel(new java.awt.BorderLayout());
        JList<String[]> list = new JList<>(optionsModel);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                String[] row = (String[]) value;
                return super.getListCellRendererComponent(l,
                        row[0] + " [" + row[1] + "] -> " + row[2], index, isSelected, cellHasFocus);
            }
        });
        panel.add(new JScrollPane(list), java.awt.BorderLayout.CENTER);
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        JButton add = new JButton("Añadir opción");
        add.addActionListener(e -> optionsModel.addElement(new String[]{"@etiqueta", "", ""}));
        JButton remove = new JButton("Quitar");
        remove.addActionListener(e -> {
            if (list.getSelectedIndex() >= 0) optionsModel.remove(list.getSelectedIndex());
        });
        buttons.add(add);
        buttons.add(remove);
        panel.add(buttons, java.awt.BorderLayout.SOUTH);
        return panel;
    }

    @Override
    protected void doOKAction() {
        StringBuilder json = new StringBuilder("{\n  \"id\": \"").append(idField.getText()).append("\",\n");
        json.append("  \"lines\": [");
        List<String[]> lines = new ArrayList<>();
        for (int i = 0; i < linesModel.size(); i++) lines.add(linesModel.get(i));
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) json.append(", ");
            json.append("{ \"speaker\": \"").append(lines.get(i)[0])
                    .append("\", \"text\": \"").append(lines.get(i)[1]).append("\" }");
        }
        json.append("],\n  \"options\": [");
        List<String[]> options = new ArrayList<>();
        for (int i = 0; i < optionsModel.size(); i++) options.add(optionsModel.get(i));
        for (int i = 0; i < options.size(); i++) {
            if (i > 0) json.append(", ");
            json.append("{ \"label\": \"").append(options.get(i)[0]).append("\"");
            if (!options.get(i)[1].isBlank())
                json.append(", \"condition\": \"").append(options.get(i)[1]).append("\"");
            if (!options.get(i)[2].isBlank())
                json.append(", \"goto\": \"").append(options.get(i)[2]).append("\"");
            json.append(" }");
        }
        json.append("]\n}");
        try {
            DialogScript.parse(json.toString());
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString());
            super.doOKAction();
        } catch (Exception ex) {
            Messages.showErrorDialog(project, "Diálogo inválido: " + ex.getMessage(), "Error");
        }
    }
}
