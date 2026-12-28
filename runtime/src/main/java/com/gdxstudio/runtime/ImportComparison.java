package com.gdxstudio.runtime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Comparación estructural de dos importaciones (1.3 F3): mismo árbol de
 * tipos, mismos ids y mismas props, ignorando el viewport. Sirve para
 * comprobar que la importación es estable entre resoluciones.
 */
public final class ImportComparison {
    public final List<String> differences = new ArrayList<>();

    private ImportComparison() {}

    public static ImportComparison compare(UiDocument a, UiDocument b) {
        ImportComparison comparison = new ImportComparison();
        comparison.compareNode(a.root, b.root, "");
        return comparison;
    }

    public boolean identical() {
        return differences.isEmpty();
    }

    private void compareNode(UiNode a, UiNode b, String path) {
        String here = path.isEmpty() ? a.id : path + "/" + a.id;
        if (b == null) {
            differences.add("Falta en la segunda captura: " + here + " (" + a.type + ")");
            return;
        }
        if (!a.type.equals(b.type))
            differences.add(here + ": tipo " + a.type + " ≠ " + b.type);
        if (!a.id.equals(b.id))
            differences.add(here + ": id " + a.id + " ≠ " + b.id);
        compareProps(a, b, here);
        compareCell(a, b, here);
        if (a.rows != null || b.rows != null) compareRows(a, b, here);
        else if (a.children != null || b.children != null) compareChildren(a, b, here);
    }

    private void compareProps(UiNode a, UiNode b, String path) {
        Map<String, Object> union = new LinkedHashMap<>(a.props);
        union.putAll(b.props);
        for (Map.Entry<String, Object> e : union.entrySet()) {
            Object va = a.props.get(e.getKey());
            Object vb = b.props.get(e.getKey());
            if (!valuesEqual(va, vb))
                differences.add(path + ": prop '" + e.getKey() + "' " + va + " ≠ " + vb);
        }
    }

    private void compareCell(UiNode a, UiNode b, String path) {
        Map<String, Object> ca = a.cell == null ? java.util.Collections.emptyMap() : a.cell;
        Map<String, Object> cb = b.cell == null ? java.util.Collections.emptyMap() : b.cell;
        Map<String, Object> union = new LinkedHashMap<>(ca);
        union.putAll(cb);
        for (Map.Entry<String, Object> e : union.entrySet()) {
            Object va = ca.get(e.getKey());
            Object vb = cb.get(e.getKey());
            if (!valuesEqual(va, vb))
                differences.add(path + ": celda '" + e.getKey() + "' " + va + " ≠ " + vb);
        }
    }

    private void compareRows(UiNode a, UiNode b, String path) {
        List<List<UiNode>> ra = a.rows == null ? java.util.Collections.emptyList() : a.rows;
        List<List<UiNode>> rb = b.rows == null ? java.util.Collections.emptyList() : b.rows;
        if (ra.size() != rb.size()) {
            differences.add(path + ": " + ra.size() + " filas ≠ " + rb.size() + " filas");
            return;
        }
        for (int r = 0; r < ra.size(); r++) {
            if (ra.get(r).size() != rb.get(r).size()) {
                differences.add(path + ": fila " + r + " tiene " + ra.get(r).size()
                        + " celdas ≠ " + rb.get(r).size());
                continue;
            }
            for (int c = 0; c < ra.get(r).size(); c++)
                compareNode(ra.get(r).get(c), rb.get(r).get(c), path);
        }
    }

    private void compareChildren(UiNode a, UiNode b, String path) {
        List<UiNode> ca = a.children == null ? java.util.Collections.emptyList() : a.children;
        List<UiNode> cb = b.children == null ? java.util.Collections.emptyList() : b.children;
        if (ca.size() != cb.size()) {
            differences.add(path + ": " + ca.size() + " hijos ≠ " + cb.size() + " hijos");
            return;
        }
        for (int i = 0; i < ca.size(); i++) compareNode(ca.get(i), cb.get(i), path);
    }

    private static boolean valuesEqual(Object a, Object b) {
        if (a instanceof Number && b instanceof Number)
            return ((Number) a).doubleValue() == ((Number) b).doubleValue();
        if (a instanceof String[] && b instanceof String[])
            return java.util.Arrays.equals((String[]) a, (String[]) b);
        return java.util.Objects.equals(a, b);
    }
}
