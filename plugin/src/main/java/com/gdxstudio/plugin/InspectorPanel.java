package com.gdxstudio.plugin;

import com.gdxstudio.runtime.PropDef;
import com.gdxstudio.runtime.UiNode;
import com.gdxstudio.runtime.WidgetDef;
import com.gdxstudio.runtime.WidgetRegistry;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/**
 * Inspector: propiedades del widget seleccionado y, por separado, las de su
 * celda si su padre es una Table. Los cambios actualizan el documento.
 */
public final class InspectorPanel extends JPanel {
    private static final String[] CELL_NUMBERS = {"width", "height", "pad", "padTop", "padBottom", "padLeft", "padRight", "colspan", "align"};
    private static final String[] CELL_BOOLS = {"expandX", "expandY", "fillX", "fillY"};

    private final EditorState state;

    public InspectorPanel(EditorState state) {
        this.state = state;
        setLayout(new BorderLayout());
        refresh();
    }

    public void refresh() {
        removeAll();
        UiNode node = state.selectedNode();
        if (node == null) {
            add(new JLabel("Sin selección"), BorderLayout.CENTER);
            revalidate();
            repaint();
            return;
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 4, 4));
        form.add(new JLabel("Tipo"));
        form.add(new JLabel(node.type));
        form.add(new JLabel("id"));
        form.add(new JLabel(node.id));
        WidgetDef def = WidgetRegistry.lookup(node.type);
        if (def != null) {
            for (Map.Entry<String, PropDef> e : def.props.entrySet())
                form.add(propField(node, e.getKey(), e.getValue()));
        }
        UiNode parent = state.findParent(node.id);
        if (parent != null && "Table".equals(parent.type)) {
            form.add(new JLabel("— Celda —"));
            form.add(new JLabel(""));
            for (String key : CELL_NUMBERS) form.add(cellField(node, key, false));
            for (String key : CELL_BOOLS) form.add(cellField(node, key, true));
        }
        form.add(new JLabel("— Animaciones —"));
        form.add(new JLabel(""));
        form.add(animationList(node));
        add(new JScrollPane(form), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private JComponent animationList(UiNode node) {
        JPanel panel = new JPanel(new BorderLayout());
        javax.swing.DefaultListModel<String> model = new javax.swing.DefaultListModel<>();
        java.util.List<com.gdxstudio.runtime.UiAnimation> animations =
                node.animations == null ? new java.util.ArrayList<>() : node.animations;
        for (com.gdxstudio.runtime.UiAnimation animation : animations)
            model.addElement(animation.type + " (" + animation.duration + "s)");
        JList<String> list = new JList<>(model);
        JComboBox<String> typeCombo = new JComboBox<>(
                new String[]{"fadeIn", "fadeOut", "moveBy", "moveTo", "scaleTo", "rotateTo"});
        JTextField durationField = new JTextField("0.5");
        JButton add = new JButton("Añadir");
        add.addActionListener(e -> {
            com.gdxstudio.runtime.UiAnimation animation = new com.gdxstudio.runtime.UiAnimation();
            animation.type = (String) typeCombo.getSelectedItem();
            try {
                animation.duration = Double.parseDouble(durationField.getText());
            } catch (NumberFormatException ignored) {
                animation.duration = 0.5;
            }
            java.util.List<com.gdxstudio.runtime.UiAnimation> updated = new java.util.ArrayList<>(animations);
            updated.add(animation);
            state.updateAnimations(node, updated);
            refresh();
        });
        JButton remove = new JButton("Quitar");
        remove.addActionListener(e -> {
            int index = list.getSelectedIndex();
            if (index >= 0) {
                java.util.List<com.gdxstudio.runtime.UiAnimation> updated = new java.util.ArrayList<>(animations);
                updated.remove(index);
                state.updateAnimations(node, updated);
                refresh();
            }
        });
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(typeCombo);
        controls.add(durationField);
        controls.add(add);
        controls.add(remove);
        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private JComponent propField(UiNode node, String key, PropDef def) {
        Object current = node.props.getOrDefault(key, def.defaultValue);
        JComponent control;
        if (def.type == Boolean.class) {
            JCheckBox box = new JCheckBox("", Boolean.TRUE.equals(current));
            box.addActionListener(e -> state.updateProp(node, key, box.isSelected()));
            control = box;
        } else if (def.type == Number.class) {
            JTextField field = new JTextField(String.valueOf(current));
            field.addActionListener(e -> {
                try {
                    state.updateProp(node, key, parseNumber(field.getText()));
                } catch (NumberFormatException ignored) {
                    field.setText(String.valueOf(current));
                }
            });
            control = field;
        } else if (def.type == String[].class) {
            JTextField field = new JTextField(String.join(", ", (String[]) current));
            field.addActionListener(e -> state.updateProp(node, key,
                    field.getText().isBlank() ? new String[0] : field.getText().split("\\s*,\\s*")));
            control = field;
        } else {
            JTextField field = new JTextField(current == null ? "" : String.valueOf(current));
            field.addActionListener(e -> state.updateProp(node, key, field.getText()));
            control = field;
        }
        JPanel row = new JPanel(new BorderLayout());
        row.add(new JLabel(key), BorderLayout.WEST);
        row.add(control, BorderLayout.CENTER);
        return row;
    }

    private JComponent cellField(UiNode node, String key, boolean bool) {
        Object current = node.cell == null ? null : node.cell.get(key);
        if (bool) {
            JCheckBox box = new JCheckBox(key, Boolean.TRUE.equals(current));
            box.addActionListener(e -> state.updateCell(node, key, box.isSelected()));
            return box;
        }
        JPanel row = new JPanel(new BorderLayout());
        row.add(new JLabel(key), BorderLayout.WEST);
        JTextField field = new JTextField(current == null ? "" : String.valueOf(current));
        field.addActionListener(e -> {
            try {
                if (!field.getText().isBlank()) state.updateCell(node, key, parseNumber(field.getText()));
            } catch (NumberFormatException ignored) {
                field.setText(current == null ? "" : String.valueOf(current));
            }
        });
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private static Number parseNumber(String text) {
        return text.contains(".") || text.contains("e") || text.contains("E")
                ? Double.parseDouble(text) : Integer.parseInt(text);
    }
}
