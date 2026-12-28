package com.gdxstudio.runtime;

import com.badlogic.gdx.utils.JsonValue;

import java.util.Map;

/**
 * Serializa un {@link UiDocument} con orden de claves fijo e indentación de 2
 * espacios. Solo se escriben las propiedades que difieren del valor por
 * defecto; los campos desconocidos se reemiten tal cual.
 */
public final class UiSerializer {
    public static String serialize(UiDocument doc) {
        StringBuilder out = new StringBuilder();
        out.append("{\n");
        out.append("  \"version\": ").append(doc.version).append(",\n");
        out.append("  \"viewport\": { \"type\": ").append(quote(doc.viewportType))
                .append(", \"width\": ").append(doc.viewportWidth)
                .append(", \"height\": ").append(doc.viewportHeight).append(" },\n");
        if (doc.skin != null) out.append("  \"skin\": ").append(quote(doc.skin)).append(",\n");
        if (!doc.components.isEmpty()) {
            out.append("  \"components\": [\n");
            for (int i = 0; i < doc.components.size(); i++) {
                UiComponent component = doc.components.get(i);
                out.append("    { \"name\": ").append(quote(component.name)).append(", \"root\": ");
                writeNode(out, component.root, 2);
                out.append(i + 1 < doc.components.size() ? " },\n" : " }\n");
            }
            out.append("  ],\n");
        }
        if (doc.i18n != null) {
            out.append("  \"i18n\": {");
            if (doc.i18n.bundle != null) out.append(" \"bundle\": ").append(quote(doc.i18n.bundle)).append(",");
            out.append(" \"defaultLocale\": ").append(quote(doc.i18n.defaultLocale)).append(", \"locales\": {");
            boolean firstLocale = true;
            for (Map.Entry<String, ? extends Map<String, String>> locale : doc.i18n.locales.entrySet()) {
                out.append(firstLocale ? "" : ", ").append(quote(locale.getKey())).append(": {");
                boolean firstKey = true;
                for (Map.Entry<String, String> entry : locale.getValue().entrySet()) {
                    out.append(firstKey ? "" : ", ").append(quote(entry.getKey())).append(": ").append(quote(entry.getValue()));
                    firstKey = false;
                }
                out.append("}");
                firstLocale = false;
            }
            out.append(" } },\n");
        }
        out.append("  \"root\": ");
        writeNode(out, doc.root, 1);
        for (Map.Entry<String, JsonValue> e : doc.extra.entrySet()) {
            out.append(",\n  ").append(quote(e.getKey())).append(": ");
            writeValue(out, e.getValue(), 1);
        }
        out.append("\n}");
        return out.toString();
    }

    /** Serializa un nodo suelto (portapapeles) con el mismo formato. */
    public static String serializeNode(UiNode node) {
        StringBuilder out = new StringBuilder();
        writeNode(out, node, 0);
        return out.toString();
    }

    private static void writeNode(StringBuilder out, UiNode node, int indent) {
        String pad = pad(indent);
        String inner = pad(indent + 1);
        out.append("{\n");
        if (node.type != null)
            out.append(inner).append("\"type\": ").append(quote(node.type)).append(",\n");
        if (node.component != null)
            out.append(inner).append("\"component\": ").append(quote(node.component)).append(",\n");
        out.append(inner).append("\"id\": ").append(quote(node.id));
        StringBuilder props = new StringBuilder();
        boolean[] firstEntry = {true};
        WidgetDef def = WidgetRegistry.lookup(node.type);
        if (def != null) {
            for (Map.Entry<String, PropDef> e : def.props.entrySet()) {
                if (node.props.containsKey(e.getKey()) && !isDefault(node.props.get(e.getKey()), e.getValue().defaultValue))
                    appendProp(props, inner, firstEntry, e.getKey(), node.props.get(e.getKey()));
            }
            for (Map.Entry<String, Object> e : node.props.entrySet()) {
                if (!def.props.containsKey(e.getKey()))
                    appendProp(props, inner, firstEntry, e.getKey(), e.getValue());
            }
        } else {
            for (Map.Entry<String, Object> e : node.props.entrySet())
                appendProp(props, inner, firstEntry, e.getKey(), e.getValue());
        }
        if (props.length() > 0)
            out.append(",\n").append(inner).append("\"props\": {").append(props).append("\n").append(inner).append("}");
        if (node.rows != null) {
            out.append(",\n").append(inner).append("\"rows\": [");
            for (int r = 0; r < node.rows.size(); r++) {
                if (r > 0) out.append(",");
                out.append("\n").append(inner).append("  [");
                for (int c = 0; c < node.rows.get(r).size(); c++) {
                    if (c > 0) out.append(", ");
                    writeNode(out, node.rows.get(r).get(c), indent + 2);
                }
                out.append("]");
            }
            out.append("\n").append(inner).append("]");
        }
        if (node.children != null) {
            out.append(",\n").append(inner).append("\"children\": [");
            for (int i = 0; i < node.children.size(); i++) {
                if (i > 0) out.append(", ");
                out.append("\n").append(inner).append("  ");
                writeNode(out, node.children.get(i), indent + 2);
            }
            out.append("\n").append(inner).append("]");
        }
        if (node.cell != null && !node.cell.isEmpty()) {
            out.append(",\n").append(inner).append("\"cell\": {");
            boolean first = true;
            for (Map.Entry<String, Object> e : node.cell.entrySet()) {
                out.append(first ? " " : ", ").append(quote(e.getKey())).append(": ").append(value(e.getValue()));
                first = false;
            }
            out.append(" }");
        }
        if (node.orientation != null && !node.orientation.isEmpty()) {
            out.append(",\n").append(inner).append("\"orientation\": {");
            boolean first = true;
            for (Map.Entry<String, ? extends Map<String, Object>> entry : node.orientation.entrySet()) {
                out.append(first ? " " : ", ").append(quote(entry.getKey())).append(": {");
                boolean firstProp = true;
                for (Map.Entry<String, Object> prop : entry.getValue().entrySet()) {
                    out.append(firstProp ? " " : ", ").append(quote(prop.getKey())).append(": ").append(value(prop.getValue()));
                    firstProp = false;
                }
                out.append(" }");
                first = false;
            }
            out.append(" }");
        }
        if (node.animations != null && !node.animations.isEmpty()) {
            out.append(",\n").append(inner).append("\"animations\": [");
            for (int i = 0; i < node.animations.size(); i++) {
                UiAnimation animation = node.animations.get(i);
                out.append(i > 0 ? ", " : "").append("{ \"type\": ").append(quote(animation.type))
                        .append(", \"duration\": ").append(Double.toString(animation.duration));
                if (animation.delay != 0) out.append(", \"delay\": ").append(Double.toString(animation.delay));
                if (!animation.params.isEmpty()) {
                    out.append(", \"params\": {");
                    boolean first = true;
                    for (Map.Entry<String, Object> param : animation.params.entrySet()) {
                        out.append(first ? " " : ", ").append(quote(param.getKey())).append(": ").append(value(param.getValue()));
                        first = false;
                    }
                    out.append(" }");
                }
                out.append(" }");
            }
            out.append("]");
        }
        for (Map.Entry<String, JsonValue> e : node.extra.entrySet()) {
            out.append(",\n").append(inner).append(quote(e.getKey())).append(": ");
            writeValue(out, e.getValue(), indent + 1);
        }
        out.append("\n").append(pad).append("}");
    }

    private static void appendProp(StringBuilder props, String inner, boolean[] first,
                                   String key, Object v) {
        if (!first[0]) props.append(",");
        props.append("\n").append(inner).append("  ").append(quote(key)).append(": ").append(value(v));
        first[0] = false;
    }

    private static boolean isDefault(Object value, Object def) {
        if (def == null) return value == null;
        if (value instanceof Number && def instanceof Number)
            return ((Number) value).doubleValue() == ((Number) def).doubleValue();
        if (value instanceof String[] && def instanceof String[])
            return java.util.Arrays.equals((String[]) value, (String[]) def);
        return def.equals(value);
    }

    private static String value(Object v) {
        if (v instanceof String) return quote((String) v);
        if (v instanceof String[]) {
            String[] arr = (String[]) v;
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < arr.length; i++) {
                if (i > 0) sb.append(", ");
                sb.append(quote(arr[i]));
            }
            return sb.append("]").toString();
        }
        if (v instanceof Boolean) return v.toString();
        if (v instanceof Double) return Double.toString((Double) v);
        return String.valueOf(v);
    }

    private static void writeValue(StringBuilder out, JsonValue v, int indent) {
        String pad = pad(indent);
        if (v.isObject()) {
            out.append("{");
            boolean first = true;
            for (JsonValue child = v.child; child != null; child = child.next) {
                out.append(first ? "\n" : ",\n").append(pad).append("  ").append(quote(child.name)).append(": ");
                writeValue(out, child, indent + 1);
                first = false;
            }
            out.append(first ? "}" : "\n" + pad + "}");
        } else if (v.isArray()) {
            out.append("[");
            boolean first = true;
            for (JsonValue child = v.child; child != null; child = child.next) {
                out.append(first ? "" : ", ");
                writeValue(out, child, indent);
                first = false;
            }
            out.append("]");
        } else if (v.isString()) {
            out.append(quote(v.asString()));
        } else if (v.isNumber()) {
            out.append(v.asString());
        } else if (v.isBoolean()) {
            out.append(v.asBoolean());
        } else {
            out.append("null");
        }
    }

    private static String pad(int indent) {
        StringBuilder sb = new StringBuilder(indent * 2);
        for (int i = 0; i < indent; i++) sb.append("  ");
        return sb.toString();
    }

    static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\t': sb.append("\\t"); break;
                case '\r': sb.append("\\r"); break;
                default: sb.append(c);
            }
        }
        return sb.append("\"").toString();
    }

    private UiSerializer() {}
}
