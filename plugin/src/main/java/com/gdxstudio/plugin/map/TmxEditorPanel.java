package com.gdxstudio.plugin.map;

import com.intellij.openapi.ui.Messages;
import org.w3c.dom.Element;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Editor visual de mapas .tmx: paleta de tilesets, lienzo y lista de capas. */
public final class TmxEditorPanel extends JPanel {
    private final MapState state;
    private final MapCanvas canvas;
    private final JList<String> layerList;
    private final java.util.List<Element> layers;
    private final JComboBox<String> objectTypeCombo = new JComboBox<>(new String[]{"npc", "door", "chest", "spawn"});

    private Element canvasObjectGroup() {
        int index = layerList.getSelectedIndex();
        return index >= 0 && "objectgroup".equals(layers.get(index).getTagName())
                ? layers.get(index) : null;
    }

    public TmxEditorPanel(Path file) throws Exception {
        super(new BorderLayout());
        TmxDocument document = TmxDocument.load(file);
        state = new MapState(document);
        List<TilesetImage> tilesets = new ArrayList<>();
        for (Element tileset : document.tilesets()) {
            try {
                tilesets.add(TilesetImage.load(tileset, file.getParent()));
            } catch (Exception ignored) {
                // Tileset sin imagen: se pinta como hueco.
            }
        }
        canvas = new MapCanvas(state, tilesets);
        canvas.setZoom(1.0);
        add(toolbar(), BorderLayout.NORTH);
        add(new JScrollPane(canvas), BorderLayout.CENTER);
        add(palette(tilesets), BorderLayout.WEST);
        layers = new ArrayList<>(document.tileLayers());
        layers.addAll(document.objectLayers());
        layerList = new JList<>(layers.stream().map(e -> e.getAttribute("name")).toArray(String[]::new));
        layerList.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                Element layer = layers.get(index);
                String stateText = ("0".equals(layer.getAttribute("visible")) ? "[oculta] " : "")
                        + ("1".equals(layer.getAttribute("locked")) ? "[bloqueada] " : "")
                        + ("objectgroup".equals(layer.getTagName()) ? "[objetos] " : "");
                return super.getListCellRendererComponent(list, stateText + value, index, isSelected, cellHasFocus);
            }
        });
        layerList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && layerList.getSelectedIndex() >= 0) {
                Element layer = layers.get(layerList.getSelectedIndex());
                if ("objectgroup".equals(layer.getTagName())) {
                    canvas.setObjectGroup(layer);
                    canvas.setActiveLayer(null);
                } else {
                    canvas.setObjectGroup(null);
                    canvas.setActiveLayer(layer);
                }
            }
        });
        canvas.setObjectPlacer((x, y) -> {
            Element group = canvasObjectGroup();
            if (group == null) return;
            java.util.Map<String, String> properties = new java.util.LinkedHashMap<>();
            properties.put("type", objectTypeCombo.getSelectedItem().toString());
            TmxDocument.addObject(group, state.document().tileWidth(), state.document().tileHeight(),
                    x, y, properties);
            canvas.refresh();
        });
        JPanel layersPanel = new JPanel(new BorderLayout());
        layersPanel.setBorder(BorderFactory.createTitledBorder("Capas"));
        layersPanel.add(new JScrollPane(layerList), BorderLayout.CENTER);
        JPanel layerButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton toggleVisible = new JButton("Ocultar/mostrar");
        toggleVisible.addActionListener(e -> {
            Element layer = layers.get(layerList.getSelectedIndex());
            layer.setAttribute("visible", "0".equals(layer.getAttribute("visible")) ? "1" : "0");
            layerList.repaint();
            canvas.refresh();
        });
        JButton toggleLock = new JButton("Bloquear");
        toggleLock.addActionListener(e -> {
            Element layer = layers.get(layerList.getSelectedIndex());
            layer.setAttribute("locked", "1".equals(layer.getAttribute("locked")) ? "0" : "1");
            layerList.repaint();
        });
        layerButtons.add(toggleVisible);
        layerButtons.add(toggleLock);
        layersPanel.add(layerButtons, BorderLayout.SOUTH);
        add(layersPanel, BorderLayout.EAST);
    }

    private JComponent toolbar() {
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        for (MapCanvas.Tool tool : MapCanvas.Tool.values()) {
            JButton button = new JButton(tool.name().toLowerCase());
            button.addActionListener(e -> canvas.setTool(tool));
            toolbar.add(button);
        }
        toolbar.addSeparator();
        JButton undo = new JButton("Deshacer");
        undo.addActionListener(e -> { state.undo(); canvas.refresh(); });
        JButton redo = new JButton("Rehacer");
        redo.addActionListener(e -> { state.redo(); canvas.refresh(); });
        toolbar.add(undo);
        toolbar.add(redo);
        toolbar.addSeparator();
        JComboBox<String> zoom = new JComboBox<>(new String[]{"50%", "100%", "200%"});
        zoom.setSelectedIndex(1);
        zoom.addActionListener(e -> canvas.setZoom(switch ((String) zoom.getSelectedItem()) {
            case "50%" -> 0.5;
            case "200%" -> 2.0;
            default -> 1.0;
        }));
        toolbar.add(zoom);
        toolbar.addSeparator();
        toolbar.add(new JLabel("Objeto:"));
        toolbar.add(objectTypeCombo);
        JButton save = new JButton("Guardar");
        save.addActionListener(e -> {
            try {
                state.document().save();
                state.markSaved();
            } catch (Exception ex) {
                Messages.showErrorDialog(this, ex.getMessage(), "No se pudo guardar el mapa");
            }
        });
        toolbar.add(save);
        return toolbar;
    }

    private JComponent palette(List<TilesetImage> tilesets) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Tilesets"));
        JPanel grid = new JPanel(new GridLayout(0, 8, 1, 1));
        for (TilesetImage tileset : tilesets) {
            int count = tileset.tileCount > 0 ? tileset.tileCount : tileset.columns * 4;
            for (int i = 0; i < count; i++) {
                int gid = tileset.firstGid + i;
                JButton tile = new JButton();
                java.awt.Rectangle rect = tileset.sourceRect(gid);
                if (rect != null)
                    tile.setIcon(new ImageIcon(tileset.image.getSubimage(
                            rect.x, rect.y, rect.width, rect.height)));
                tile.setPreferredSize(new Dimension(tileset.tileWidth, tileset.tileHeight));
                tile.setToolTipText("gid " + gid);
                tile.addActionListener(e -> canvas.setSelectedGid(gid));
                grid.add(tile);
            }
        }
        panel.add(new JScrollPane(grid), BorderLayout.CENTER);
        return panel;
    }
}
