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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Recursos: estilos, drawables y fuentes de la Skin del documento, leídos
 * del JSON de la skin sin contexto GL, más los archivos de assets del
 * proyecto con vista previa (RF-29). Al pulsar un drawable se asigna como
 * prop {@code name} del nodo seleccionado si lo admite.
 */
public final class ResourcesPanel extends JPanel {
    private final EditorState state;
    private final ConsolePanel console;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final Map<String, Path> fileEntries = new HashMap<>();
    private final JLabel preview = new JLabel("Sin selección", SwingConstants.CENTER);

    public ResourcesPanel(EditorState state, ConsolePanel console) {
        this.state = state;
        this.console = console;
        setLayout(new BorderLayout());
        JList<String> list = new JList<>(model);
        list.addListSelectionListener(e -> showPreview(list.getSelectedValue()));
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
        JButton packAtlas = new JButton("Empaquetar atlas");
        packAtlas.addActionListener(e -> packAtlas());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(preview, BorderLayout.CENTER);
        bottom.add(packAtlas, BorderLayout.SOUTH);
        add(new JScrollPane(list), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        refresh();
    }

    private void packAtlas() {
        Path assets = state.file().getParent();
        try {
            AtlasPacker.pack(assets.resolve("raw"), assets.resolve("atlas"));
            console.log("Atlas empaquetado: " + assets.resolve("atlas.atlas"));
        } catch (Exception ex) {
            console.log("Error empaquetando atlas: " + ex.getMessage());
        }
    }

    private void showPreview(String selected) {
        Path file = selected == null ? null : fileEntries.get(selected);
        if (file == null) {
            preview.setIcon(null);
            preview.setText(selected == null ? "Sin selección" : selected);
            return;
        }
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            ImageIcon icon = new ImageIcon(file.toUri().toString());
            Image scaled = icon.getImage().getScaledInstance(96, 96, Image.SCALE_SMOOTH);
            preview.setIcon(new ImageIcon(scaled));
            preview.setText(file.getFileName().toString());
        } else if (name.endsWith(".ttf") || name.endsWith(".otf")) {
            preview.setIcon(null);
            preview.setText("Aa — " + file.getFileName());
        } else {
            preview.setIcon(null);
            preview.setText(file.getFileName() + " (" + file.toFile().length() / 1024 + " KB)");
        }
    }

    private void scanAssets() {
        Path assets = state.file().getParent();
        if (assets == null || !Files.isDirectory(assets)) return;
        try (Stream<Path> files = Files.walk(assets, 3)) {
            files.filter(Files::isRegularFile).sorted().forEach(file -> {
                String name = file.getFileName().toString().toLowerCase();
                String prefix = name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")
                        ? "imagen: " : name.endsWith(".ttf") || name.endsWith(".otf")
                        ? "fuente: " : name.endsWith(".wav") || name.endsWith(".mp3") || name.endsWith(".ogg")
                        ? "sonido: " : null;
                if (prefix != null) {
                    String display = prefix + assets.relativize(file);
                    fileEntries.put(display, file);
                    model.addElement(display);
                }
            });
        } catch (Exception ignored) {
            // Sin assets legibles: la lista solo muestra la Skin.
        }
    }

    public void refresh() {
        model.clear();
        fileEntries.clear();
        scanAssets();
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
