package com.gdxstudio.runtime;

import java.util.ArrayList;
import java.util.List;

/** Revisión heurística de la pantalla (D2): botones pequeños, textos
 *  posiblemente cortados y widgets fuera del viewport. */
public final class UiReview {
    public static final double MIN_TOUCH = 44.0;
    public static final int MAX_TEXT_WITHOUT_WIDTH = 24;

    public static List<String> review(UiDocument doc) {
        List<String> warnings = new ArrayList<>();
        if (doc.root != null) reviewNode(doc.root, doc, warnings);
        return warnings;
    }

    private static void reviewNode(UiNode node, UiDocument doc, List<String> warnings) {
        if ("TextButton".equals(node.type) || "CheckBox".equals(node.type)) {
            Double width = cellNumber(node, "width");
            Double height = cellNumber(node, "height");
            if ((width != null && width < MIN_TOUCH) || (height != null && height < MIN_TOUCH))
                warnings.add("Botón '" + node.id + "' demasiado pequeño para el dedo ("
                        + (width == null ? "?" : width) + "x" + (height == null ? "?" : height) + ")");
        }
        if (("Label".equals(node.type) || "TextButton".equals(node.type))
                && node.props.get("text") instanceof String) {
            String text = (String) node.props.get("text");
            if (text.length() > MAX_TEXT_WITHOUT_WIDTH && cellNumber(node, "width") == null)
                warnings.add("Texto de '" + node.id + "' posiblemente cortado (sin ancho explícito)");
        }
        if (node.props.get("x") instanceof Number) {
            double x = ((Number) node.props.get("x")).doubleValue();
            if (x < 0 || x > doc.viewportWidth)
                warnings.add("Widget '" + node.id + "' fuera de pantalla en x=" + x);
        }
        if (node.props.get("y") instanceof Number) {
            double y = ((Number) node.props.get("y")).doubleValue();
            if (y < 0 || y > doc.viewportHeight)
                warnings.add("Widget '" + node.id + "' fuera de pantalla en y=" + y);
        }
        if (node.rows != null)
            for (java.util.List<UiNode> row : node.rows)
                for (UiNode child : row) reviewNode(child, doc, warnings);
        if (node.children != null)
            for (UiNode child : node.children) reviewNode(child, doc, warnings);
    }

    private static Double cellNumber(UiNode node, String key) {
        if (node.cell == null) return null;
        Object value = node.cell.get(key);
        return value instanceof Number ? ((Number) value).doubleValue() : null;
    }

    private UiReview() {}
}
