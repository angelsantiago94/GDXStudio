package com.gdxstudio.plugin;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.gdxstudio.runtime.UiNode;
import com.gdxstudio.runtime.WidgetDef;
import com.gdxstudio.runtime.WidgetRegistry;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Recursos: estilos, drawables y fuentes de la Skin del documento, leídos
 * del JSON de la skin sin contexto GL. Al pulsar un drawable se asigna como
 * prop {@code name} del nodo seleccionado si lo admite.
 */
public final class ResourcesPanel extends JPanel {
    private final EditorState state;
    private final ConsolePanel console;
    private final DefaultListModel<String> model = new DefaultListModel<>();

    public ResourcesPanel(EditorState state, ConsolePanel console) {
        this.state = state;
        this.console = console;
        setLayout(new BorderLayout());
        JList<String> list = new JList<>(model);
        list.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() != 2) return;
                String selected = list.getSelectedValue();
                if (selected == null || !selected.startsWith("drawable: ")) return;
                UiNode node = state.selectedNode();
                WidgetDef def = node == null ? null : WidgetRegistry.lookup(node.type);
                if (def != null && def.props.containsKey("name"))
                    state.updateProp(node, "name", selected.substring("drawable: ".length()));
            }
        });
        add(new JScrollPane(list), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        model.clear();
        String skinPath = state.document().skin;
        if (skinPath == null) {
            model.addElement("El documento no declara skin");
            return;
        }
        Path file = resolveSkin(skinPath);
        if (file == null || !Files.isRegularFile(file)) {
            model.addElement("Skin no encontrada: " + skinPath);
            console.log("Skin no encontrada: " + skinPath);
            return;
        }
        try {
            JsonValue root = new JsonReader().parse(Files.readString(file));
            for (JsonValue child = root.child; child != null; child = child.next) {
                switch (child.name) {
                    case "drawables" -> {
                        for (JsonValue d = child.child; d != null; d = d.next) model.addElement("drawable: " + d.name);
                    }
                    case "fonts" -> {
                        for (JsonValue f = child.child; f != null; f = f.next) model.addElement("fuente: " + f.name);
                    }
                    default -> model.addElement("estilo: " + child.name);
                }
            }
        } catch (Exception e) {
            model.addElement("Skin ilegible: " + e.getMessage());
            console.log("Skin ilegible: " + e.getMessage());
        }
    }

    private Path resolveSkin(String skinPath) {
        Path base = state.file().getParent();
        for (int i = 0; i < 6 && base != null; i++) {
            Path candidate = base.resolve(skinPath);
            if (Files.isRegularFile(candidate)) return candidate;
            base = base.getParent();
        }
        return null;
    }
}
