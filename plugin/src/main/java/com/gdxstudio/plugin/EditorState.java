package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiNode;
import com.gdxstudio.runtime.UiParser;
import com.gdxstudio.runtime.UiSerializer;
import com.gdxstudio.runtime.WidgetDef;
import com.gdxstudio.runtime.WidgetRegistry;

import javax.swing.event.ChangeListener;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Estado de un editor .ui.json: documento, selección, guardado atómico y
 * copia de recuperación cada 60 s. Sin dependencias de IDEA: testeable.
 */
public final class EditorState {
    public interface Listener {
        void onDocumentChanged();

        void onSelectionChanged(UiNode node);

        void onDirtyChanged(boolean dirty);
    }

    /** Recibe cada edición deshacer (antes/después) para registrarla en IDEA. */
    public interface EditHook {
        void onEdit(String before, String after, String label);
    }

    private final Path file;
    private UiDocument document;
    private String selectedId;
    private boolean dirty;
    private final List<Listener> listeners = new ArrayList<>();
    private final javax.swing.Timer recoveryTimer;
    private EditHook editHook;
    private String clipboard;

    public EditorState(Path file) {
        this.file = file;
        load();
        recoveryTimer = new javax.swing.Timer(60_000, e -> writeRecovery());
        recoveryTimer.setRepeats(true);
        recoveryTimer.start();
    }

    /** Recarga el documento desde el disco (tras ediciones externas). */
    public void reload() {
        load();
        fireDocumentChanged();
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void setEditHook(EditHook hook) {
        this.editHook = hook;
    }

    public String snapshot() {
        return UiSerializer.serialize(document);
    }

    /** Restaura el documento desde un snapshot (deshacer/rehacer). */
    public void restore(String json) {
        document = UiParser.parse(json);
        if (selectedId == null || findById(document.root, selectedId) == null) selectedId = document.root.id;
        setDirty(true);
        fireDocumentChanged();
    }

    /** Ejecuta una mutación registrando antes/después para el deshacer. */
    private void mutate(String label, Runnable op) {
        String before = snapshot();
        op.run();
        String after = snapshot();
        if (!before.equals(after)) {
            if (editHook != null) editHook.onEdit(before, after, label);
            setDirty(true);
            fireDocumentChanged();
        }
    }

    public UiDocument document() {
        return document;
    }

    public Path file() {
        return file;
    }

    public boolean isDirty() {
        return dirty;
    }

    public UiNode selectedNode() {
        return selectedId == null ? null : findById(document.root, selectedId);
    }

    public void select(String id) {
        selectedId = id;
        for (Listener l : listeners) l.onSelectionChanged(selectedNode());
    }

    public void load() {
        String text = readFile(file);
        document = UiParser.parse(text);
        selectedId = document.root.id;
        setDirty(false);
        fireDocumentChanged();
    }

    public void save() throws IOException {
        ScreenManager.writeAtomic(file, UiSerializer.serialize(document));
        setDirty(false);
    }

    public void writeRecovery() {
        if (!dirty) return;
        try {
            Files.writeString(recoveryFile(), UiSerializer.serialize(document));
        } catch (IOException ignored) {
            // La recuperación es un extra: no debe tumbar el editor.
        }
    }

    public boolean hasNewerRecovery() {
        Path recovery = recoveryFile();
        if (!Files.isRegularFile(recovery)) return false;
        try {
            return Files.getLastModifiedTime(recovery).toMillis() > lastModified(file);
        } catch (IOException e) {
            return false;
        }
    }

    public void loadRecovery() {
        document = UiParser.parse(readFile(recoveryFile()));
        selectedId = document.root.id;
        setDirty(true);
        fireDocumentChanged();
    }

    private Path recoveryFile() {
        return file.resolveSibling(file.getFileName() + ".recovery");
    }

    private static long lastModified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    private static String readFile(Path p) {
        try {
            return Files.readString(p);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + p, e);
        }
    }

    /** Añade un widget del tipo dado bajo la selección (o bajo la raíz). */
    public void addNode(String type) {
        UiNode parent = selectedNode();
        if (parent == null || !acceptsChild(parent)) parent = document.root;
        addNodeUnder(type, parent.id);
    }

    public void addNodeUnder(String type, String parentId) {
        mutate("Añadir " + type, () -> {
            UiNode parent = findById(document.root, parentId);
            if (parent == null || !acceptsChild(parent)) parent = document.root;
            UiNode node = new UiNode();
            node.type = type;
            node.id = uniqueId(type.toLowerCase());
            insertChild(parent, node);
            select(node.id);
        });
    }

    private void insertChild(UiNode parent, UiNode node) {
        if ("Table".equals(parent.type)) {
            if (parent.rows == null) parent.rows = new ArrayList<>();
            List<UiNode> row = new ArrayList<>();
            row.add(node);
            parent.rows.add(row);
        } else {
            if (parent.children == null) parent.children = new ArrayList<>();
            parent.children.add(node);
        }
    }

    public void deleteSelected() {
        UiNode node = selectedNode();
        if (node == null || node == document.root) return;
        mutate("Eliminar " + node.id, () -> {
            UiNode parent = findParent(node.id);
            if (parent != null) removeChild(parent, node);
            select(parent == null ? document.root.id : parent.id);
        });
    }

    /** Mueve un nodo bajo otro padre. Devuelve false si no es válido. */
    public boolean moveNode(String id, String newParentId) {
        UiNode node = findById(document.root, id);
        UiNode newParent = findById(document.root, newParentId);
        if (node == null || newParent == null || node == document.root || node == newParent
                || findById(node, newParentId) != null || !acceptsChild(newParent)) return false;
        mutate("Mover " + id, () -> {
            UiNode oldParent = findParent(id);
            if (oldParent != null) removeChild(oldParent, node);
            insertChild(newParent, node);
            select(id);
        });
        return true;
    }

    private void removeChild(UiNode parent, UiNode node) {
        if (parent.rows != null) {
            for (List<UiNode> row : new ArrayList<>(parent.rows)) {
                if (row.remove(node) && row.isEmpty()) parent.rows.remove(row);
            }
        }
        if (parent.children != null) parent.children.remove(node);
    }

    public void copySelected() {
        UiNode node = selectedNode();
        if (node != null) clipboard = UiSerializer.serializeNode(node);
    }

    public void cutSelected() {
        copySelected();
        deleteSelected();
    }

    public void paste() {
        if (clipboard == null || clipboard.isBlank()) return;
        UiNode selected = selectedNode();
        UiNode parent = selected == null || !acceptsChild(selected) ? document.root : selected;
        mutate("Pegar", () -> {
            UiNode node = UiParser.parseNode(clipboard);
            regenerateIds(node);
            insertChild(parent, node);
            select(node.id);
        });
    }

    public void duplicateSelected() {
        copySelected();
        paste();
    }

    private void regenerateIds(UiNode node) {
        node.id = uniqueId(node.type.toLowerCase());
        for (UiNode child : allChildren(node)) regenerateIds(child);
    }

    public void setViewport(int width, int height) {
        mutate("Viewport " + width + "x" + height, () -> {
            document.viewportWidth = width;
            document.viewportHeight = height;
        });
    }

    public void setViewportType(String type) {
        mutate("Viewport " + type, () -> document.viewportType = type);
    }

    private boolean acceptsChild(UiNode node) {
        WidgetDef def = WidgetRegistry.lookup(node.type);
        if (def == null) return false;
        switch (def.childRule) {
            case ANY: return true;
            case EXACTLY_1: return childCount(node) < 1;
            case EXACTLY_2: return childCount(node) < 2;
            default: return false;
        }
    }

    private int childCount(UiNode node) {
        if (node.rows != null) return node.rows.stream().mapToInt(List::size).sum();
        return node.children == null ? 0 : node.children.size();
    }

    private String uniqueId(String base) {
        String id = base;
        int n = 2;
        while (findById(document.root, id) != null) id = base + n++;
        return id;
    }

    public void updateAnimations(UiNode node, java.util.List<com.gdxstudio.runtime.UiAnimation> animations) {
        mutate("Editar animaciones", () -> node.animations = animations);
    }

    public void updateProp(UiNode node, String key, Object value) {
        mutate("Editar " + key, () -> {
            WidgetDef def = WidgetRegistry.lookup(node.type);
            if (def != null && def.props.containsKey(key) && isDefault(value, def.props.get(key).defaultValue)) {
                node.props.remove(key);
            } else {
                node.props.put(key, value);
            }
        });
    }

    public void updateCell(UiNode node, String key, Object value) {
        mutate("Editar celda " + key, () -> {
            if (node.cell == null) node.cell = new java.util.LinkedHashMap<>();
            node.cell.put(key, value);
        });
    }

    public UiNode findParent(String id) {
        return findParent(document.root, id);
    }

    private UiNode findParent(UiNode node, String id) {
        for (UiNode child : allChildren(node)) {
            if (id.equals(child.id)) return node;
            UiNode found = findParent(child, id);
            if (found != null) return found;
        }
        return null;
    }

    public static List<UiNode> allChildren(UiNode node) {
        List<UiNode> result = new ArrayList<>();
        if (node.rows != null) for (List<UiNode> row : node.rows) result.addAll(row);
        if (node.children != null) result.addAll(node.children);
        return result;
    }

    public static UiNode findById(UiNode node, String id) {
        if (node == null) return null;
        if (id.equals(node.id)) return node;
        for (UiNode child : allChildren(node)) {
            UiNode found = findById(child, id);
            if (found != null) return found;
        }
        return null;
    }

    private static boolean isDefault(Object value, Object def) {
        if (def == null) return value == null;
        if (value instanceof Number && def instanceof Number)
            return ((Number) value).doubleValue() == ((Number) def).doubleValue();
        if (value instanceof String[] && def instanceof String[])
            return java.util.Arrays.equals((String[]) value, (String[]) def);
        return def.equals(value);
    }

    private void markDirty() {
        setDirty(true);
        fireDocumentChanged();
    }

    private void setDirty(boolean value) {
        if (dirty == value) return;
        dirty = value;
        for (Listener l : listeners) l.onDirtyChanged(dirty);
    }

    private void fireDocumentChanged() {
        for (Listener l : listeners) l.onDocumentChanged();
    }

    public void dispose() {
        recoveryTimer.stop();
    }
}
