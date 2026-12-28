package com.gdxstudio.plugin.map;

import org.w3c.dom.Element;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Lienzo del editor de mapas: dibuja las capas y aplica las herramientas. */
public final class MapCanvas extends JPanel {
    public enum Tool { BRUSH, ERASER, FILL, RECT, SELECT }

    private final MapState state;
    private final List<TilesetImage> tilesets;
    private Element activeLayer;
    private int selectedGid = 1;
    private Tool tool = Tool.BRUSH;
    private double zoom = 1.0;
    private Point dragStart;
    private Point dragEnd;
    private int[][] clipboard;
    private int clipboardWidth;
    private int clipboardHeight;
    private Point pasteAnchor;
    private Element objectGroup;
    private String objectType = "npc";
    private java.util.function.BiConsumer<Integer, Integer> objectPlacer;

    public void setObjectGroup(Element group) {
        objectGroup = group;
        repaint();
    }

    public void setObjectType(String type) {
        objectType = type;
    }

    public void setObjectPlacer(java.util.function.BiConsumer<Integer, Integer> placer) {
        objectPlacer = placer;
    }
    private final java.util.Map<Element, int[]> gidCache = new java.util.IdentityHashMap<>();
    private long cachedVersion = -1;

    private int[] gidsFor(Element layer) {
        if (cachedVersion != state.version()) {
            gidCache.clear();
            cachedVersion = state.version();
        }
        return gidCache.computeIfAbsent(layer, state.document()::gids);
    }

    public MapCanvas(MapState state, List<TilesetImage> tilesets) {
        this.state = state;
        this.tilesets = tilesets;
        if (!state.document().tileLayers().isEmpty()) activeLayer = state.document().tileLayers().get(0);
        setBackground(Color.BLACK);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { start(e); }
            @Override public void mouseReleased(MouseEvent e) { finish(e); }
        });
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) { drag(e); }
        });
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("control C"), "copy");
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("control V"), "paste");
        getActionMap().put("copy", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { copySelection(); }
        });
        getActionMap().put("paste", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { pasteAnchor = null; }
        });
    }

    public void setActiveLayer(Element layer) {
        activeLayer = layer;
        repaint();
    }

    public void setSelectedGid(int gid) {
        selectedGid = gid;
    }

    public void setTool(Tool tool) {
        this.tool = tool;
        dragStart = null;
        dragEnd = null;
        repaint();
    }

    public void setZoom(double zoom) {
        this.zoom = zoom;
        setPreferredSize(new Dimension(
                (int) (state.document().width() * state.document().tileWidth() * zoom),
                (int) (state.document().height() * state.document().tileHeight() * zoom)));
        revalidate();
        repaint();
    }

    public void refresh() {
        repaint();
    }

    private int[] cellAt(MouseEvent e) {
        int x = (int) (e.getX() / (state.document().tileWidth() * zoom));
        int y = (int) (e.getY() / (state.document().tileHeight() * zoom));
        return new int[]{x, y};
    }

    private void start(MouseEvent e) {
        int[] cell = cellAt(e);
        if (objectGroup != null) {
            if (objectPlacer != null) objectPlacer.accept(cell[0], cell[1]);
            repaint();
            return;
        }
        if (activeLayer == null || "1".equals(activeLayer.getAttribute("locked"))) return;
        if (tool == Tool.BRUSH || tool == Tool.ERASER) paintCell(cell[0], cell[1]);
        else if (tool == Tool.FILL) fill(cell[0], cell[1]);
        else {
            dragStart = new Point(cell[0], cell[1]);
            dragEnd = dragStart;
        }
    }

    private void drag(MouseEvent e) {
        int[] cell = cellAt(e);
        if (tool == Tool.BRUSH || tool == Tool.ERASER) paintCell(cell[0], cell[1]);
        else if (dragStart != null) {
            dragEnd = new Point(cell[0], cell[1]);
            repaint();
        }
    }

    private void finish(MouseEvent e) {
        if (dragStart == null || dragEnd == null) return;
        int x1 = Math.min(dragStart.x, dragEnd.x), x2 = Math.max(dragStart.x, dragEnd.x);
        int y1 = Math.min(dragStart.y, dragEnd.y), y2 = Math.max(dragStart.y, dragEnd.y);
        if (tool == Tool.RECT) {
            List<MapState.Change> changes = new ArrayList<>();
            for (int y = y1; y <= y2; y++)
                for (int x = x1; x <= x2; x++) {
                    int current = state.document().getTile(activeLayer, x, y);
                    if (current != selectedGid)
                        changes.add(new MapState.Change(activeLayer, x, y, current, selectedGid));
                }
            state.apply(changes);
        }
        dragStart = null;
        dragEnd = null;
        repaint();
    }

    private void paintCell(int x, int y) {
        if (activeLayer == null || x < 0 || y < 0) return;
        int width = Integer.parseInt(activeLayer.getAttribute("width"));
        int height = Integer.parseInt(activeLayer.getAttribute("height"));
        if (x >= width || y >= height) return;
        int gid = tool == Tool.ERASER ? 0 : selectedGid;
        if (gid != 0) {
            for (TilesetImage tileset : tilesets) {
                if (!TmxDocument.children(tileset.tileset, "terrain").isEmpty()
                        && gid >= tileset.firstGid) {
                    AutotilePainter painter = new AutotilePainter(tileset.tileset);
                    if (painter.supports(gid)) {
                        int[][] neighborhood = new int[height][width];
                        int[] cached = gidsFor(activeLayer);
                        for (int yy = 0; yy < height; yy++)
                            for (int xx = 0; xx < width; xx++)
                                neighborhood[yy][xx] = cached[yy * width + xx];
                        neighborhood[y][x] = gid;
                        gid = painter.resolve(AutotilePainter.maskAt(neighborhood, x, y, gid), gid);
                    }
                    break;
                }
            }
        }
        int current = state.document().getTile(activeLayer, x, y);
        if (current != gid)
            state.apply(List.of(new MapState.Change(activeLayer, x, y, current, gid)));
        repaint();
    }

    private void fill(int x, int y) {
        int width = Integer.parseInt(activeLayer.getAttribute("width"));
        int height = Integer.parseInt(activeLayer.getAttribute("height"));
        if (x < 0 || y < 0 || x >= width || y >= height) return;
        int target = state.document().getTile(activeLayer, x, y);
        int gid = tool == Tool.ERASER ? 0 : selectedGid;
        if (target == gid) return;
        List<MapState.Change> changes = new ArrayList<>();
        boolean[][] visited = new boolean[height][width];
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        queue.add(new int[]{x, y});
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            if (cell[0] < 0 || cell[1] < 0 || cell[0] >= width || cell[1] >= height
                    || visited[cell[1]][cell[0]]) continue;
            visited[cell[1]][cell[0]] = true;
            if (state.document().getTile(activeLayer, cell[0], cell[1]) != target) continue;
            changes.add(new MapState.Change(activeLayer, cell[0], cell[1], target, gid));
            queue.add(new int[]{cell[0] + 1, cell[1]});
            queue.add(new int[]{cell[0] - 1, cell[1]});
            queue.add(new int[]{cell[0], cell[1] + 1});
            queue.add(new int[]{cell[0], cell[1] - 1});
        }
        state.apply(changes);
        repaint();
    }

    private void copySelection() {
        if (dragStart == null || dragEnd == null || activeLayer == null) return;
        int x1 = Math.min(dragStart.x, dragEnd.x), x2 = Math.max(dragStart.x, dragEnd.x);
        int y1 = Math.min(dragStart.y, dragEnd.y), y2 = Math.max(dragStart.y, dragEnd.y);
        clipboardWidth = x2 - x1 + 1;
        clipboardHeight = y2 - y1 + 1;
        clipboard = new int[clipboardHeight][clipboardWidth];
        for (int y = 0; y < clipboardHeight; y++)
            for (int x = 0; x < clipboardWidth; x++)
                clipboard[y][x] = state.document().getTile(activeLayer, x1 + x, y1 + y);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D graphics = (Graphics2D) g;
        graphics.scale(zoom, zoom);
        int tileWidth = state.document().tileWidth();
        int tileHeight = state.document().tileHeight();
        for (Element layer : state.document().tileLayers()) {
            if ("0".equals(layer.getAttribute("visible"))) continue;
            int width = Integer.parseInt(layer.getAttribute("width"));
            int height = Integer.parseInt(layer.getAttribute("height"));
            int[] gids = gidsFor(layer);
            for (int y = 0; y < height; y++)
                for (int x = 0; x < width; x++) {
                    int gid = gids[y * width + x];
                    if (gid == 0) continue;
                    for (TilesetImage tileset : tilesets) {
                        java.awt.Rectangle rect = tileset.sourceRect(gid);
                        if (rect != null) {
                            graphics.drawImage(tileset.image, x * tileWidth, y * tileHeight,
                                    x * tileWidth + tileWidth, y * tileHeight + tileHeight,
                                    rect.x, rect.y, rect.x + rect.width, rect.y + rect.height, null);
                            break;
                        }
                    }
                }
        }
        graphics.setColor(new Color(0, 0, 0, 60));
        for (int x = 0; x <= state.document().width(); x++)
            graphics.drawLine(x * tileWidth, 0, x * tileWidth, state.document().height() * tileHeight);
        for (int y = 0; y <= state.document().height(); y++)
            graphics.drawLine(0, y * tileHeight, state.document().width() * tileWidth, y * tileHeight);
        if (dragStart != null && dragEnd != null) {
            graphics.setColor(Color.YELLOW);
            graphics.drawRect(Math.min(dragStart.x, dragEnd.x) * tileWidth,
                    Math.min(dragStart.y, dragEnd.y) * tileHeight,
                    (Math.abs(dragEnd.x - dragStart.x) + 1) * tileWidth,
                    (Math.abs(dragEnd.y - dragStart.y) + 1) * tileHeight);
        }
        if (objectGroup != null) {
            graphics.setColor(Color.CYAN);
            for (Element object : TmxDocument.children(objectGroup, "object")) {
                int ox = Integer.parseInt(object.getAttribute("x")) / tileWidth;
                int oy = Integer.parseInt(object.getAttribute("y")) / tileHeight;
                graphics.drawRect(ox * tileWidth, oy * tileHeight, tileWidth, tileHeight);
                String type = TmxDocument.properties(object).getOrDefault("type", "?");
                graphics.drawString(type, ox * tileWidth + 2, oy * tileHeight + 12);
            }
        }
    }

    public int getSelectedGid() {
        return selectedGid;
    }
}
