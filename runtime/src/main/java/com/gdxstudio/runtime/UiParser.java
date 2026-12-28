package com.gdxstudio.runtime;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

/** Convierte texto .ui.json en {@link UiDocument}, validando el formato. */
public final class UiParser {
    public static final int SUPPORTED_VERSION = 3;

    public static UiDocument parse(String json) {
        JsonValue root;
        try {
            root = new JsonReader().parse(json);
        } catch (Exception e) {
            throw new UiException("JSON inválido: " + e.getMessage(), e);
        }
        if (root == null || !root.isObject()) throw new UiException("La raíz debe ser un objeto JSON");
        UiDocument doc = new UiDocument();
        int parsedVersion = root.getInt("version", 1);
        if (parsedVersion < 1 || parsedVersion > SUPPORTED_VERSION)
            throw new UiException("Versión no soportada: " + parsedVersion + " (se admiten 1, 2 y " + SUPPORTED_VERSION + ")");
        // Migración v1/v2 -> v3: los campos nuevos nacen vacíos y el documento
        // se reescribe con version 3 al guardar.
        doc.version = SUPPORTED_VERSION;
        JsonValue viewport = root.get("viewport");
        if (viewport != null && viewport.isObject()) {
            doc.viewportType = viewport.getString("type", "extend");
            doc.viewportWidth = viewport.getInt("width", 1280);
            doc.viewportHeight = viewport.getInt("height", 720);
        }
        if (root.has("skin")) doc.skin = root.getString("skin");
        JsonValue components = root.get("components");
        if (components != null) {
            if (!components.isArray()) throw new UiException("'components' debe ser un array");
            for (JsonValue c = components.child; c != null; c = c.next) {
                UiComponent component = new UiComponent();
                component.name = c.getString("name", null);
                if (component.name == null || c.get("root") == null)
                    throw new UiException("Cada componente necesita 'name' y 'root'");
                component.root = parseNode(c.get("root"));
                doc.components.add(component);
            }
        }
        JsonValue i18n = root.get("i18n");
        if (i18n != null) doc.i18n = parseI18n(i18n);
        JsonValue rootNode = root.get("root");
        if (rootNode == null) throw new UiException("Falta el nodo 'root'");
        doc.root = parseNode(rootNode);
        for (JsonValue child = root.child; child != null; child = child.next) {
            if (!isKnownTopLevel(child.name)) doc.extra.put(child.name, child);
        }
        validate(doc.root, new HashSet<String>());
        return doc;
    }

    private static I18nData parseI18n(JsonValue v) {
        I18nData data = new I18nData();
        data.bundle = v.getString("bundle", null);
        data.defaultLocale = v.getString("defaultLocale", "es");
        JsonValue locales = v.get("locales");
        if (locales != null) {
            for (JsonValue locale = locales.child; locale != null; locale = locale.next) {
                LinkedHashMap<String, String> byKey = new LinkedHashMap<>();
                for (JsonValue entry = locale.child; entry != null; entry = entry.next)
                    byKey.put(entry.name, entry.asString());
                data.locales.put(locale.name, byKey);
            }
        }
        return data;
    }

    private static boolean isKnownTopLevel(String name) {
        return "version".equals(name) || "viewport".equals(name) || "skin".equals(name) || "root".equals(name)
                || "components".equals(name) || "i18n".equals(name);
    }

    /** Parsea un nodo suelto (portapapeles), sin validación de unicidad global. */
    public static UiNode parseNode(String json) {
        JsonValue value;
        try {
            value = new JsonReader().parse(json);
        } catch (Exception e) {
            throw new UiException("JSON inválido: " + e.getMessage(), e);
        }
        return parseNode(value);
    }

    private static UiNode parseNode(JsonValue v) {
        if (!v.isObject()) throw new UiException("Cada nodo debe ser un objeto JSON");
        UiNode node = new UiNode();
        node.type = v.getString("type", null);
        node.component = v.getString("component", null);
        if (node.type == null && node.component == null) throw new UiException("Nodo sin 'type' ni 'component'");
        node.id = v.getString("id", null);
        if (node.id == null) throw new UiException("Nodo de tipo '" + node.type + "' sin 'id'");
        JsonValue props = v.get("props");
        if (props != null) {
            if (!props.isObject()) throw new UiException("Las props de '" + node.id + "' deben ser un objeto");
            for (JsonValue p = props.child; p != null; p = p.next) node.props.put(p.name, scalar(p, node.id));
        }
        JsonValue rows = v.get("rows");
        if (rows != null) {
            if (!rows.isArray()) throw new UiException("'rows' de '" + node.id + "' debe ser un array");
            node.rows = new ArrayList<>();
            for (JsonValue row = rows.child; row != null; row = row.next) {
                if (!row.isArray()) throw new UiException("Cada fila de '" + node.id + "' debe ser un array");
                java.util.List<UiNode> parsed = new ArrayList<>();
                for (JsonValue item = row.child; item != null; item = item.next) parsed.add(parseNode(item));
                node.rows.add(parsed);
            }
        }
        JsonValue children = v.get("children");
        if (children != null) {
            if (!children.isArray()) throw new UiException("'children' de '" + node.id + "' debe ser un array");
            node.children = new ArrayList<>();
            for (JsonValue item = children.child; item != null; item = item.next) node.children.add(parseNode(item));
        }
        JsonValue cell = v.get("cell");
        if (cell != null) {
            if (!cell.isObject()) throw new UiException("'cell' de '" + node.id + "' debe ser un objeto");
            node.cell = new LinkedHashMap<>();
            for (JsonValue c = cell.child; c != null; c = c.next) node.cell.put(c.name, scalar(c, node.id));
        }
        JsonValue orientation = v.get("orientation");
        if (orientation != null) {
            if (!orientation.isObject()) throw new UiException("'orientation' de '" + node.id + "' debe ser un objeto");
            node.orientation = new LinkedHashMap<>();
            for (JsonValue o = orientation.child; o != null; o = o.next) {
                LinkedHashMap<String, Object> overrides = new LinkedHashMap<>();
                for (JsonValue p = o.child; p != null; p = p.next) overrides.put(p.name, scalar(p, node.id));
                node.orientation.put(o.name, overrides);
            }
        }
        JsonValue animations = v.get("animations");
        if (animations != null) {
            if (!animations.isArray()) throw new UiException("'animations' de '" + node.id + "' debe ser un array");
            node.animations = new java.util.ArrayList<>();
            for (JsonValue a = animations.child; a != null; a = a.next) {
                UiAnimation animation = new UiAnimation();
                animation.type = a.getString("type", null);
                if (animation.type == null) throw new UiException("Animación sin 'type' en '" + node.id + "'");
                animation.duration = a.getDouble("duration", 0.5);
                animation.delay = a.getDouble("delay", 0);
                JsonValue params = a.get("params");
                if (params != null)
                    for (JsonValue p = params.child; p != null; p = p.next)
                        animation.params.put(p.name, scalar(p, node.id));
                node.animations.add(animation);
            }
        }
        for (JsonValue child = v.child; child != null; child = child.next) {
            if (!isKnownNodeKey(child.name)) node.extra.put(child.name, child);
        }
        return node;
    }

    private static boolean isKnownNodeKey(String name) {
        return "type".equals(name) || "id".equals(name) || "props".equals(name)
                || "rows".equals(name) || "children".equals(name) || "cell".equals(name)
                || "component".equals(name) || "orientation".equals(name) || "animations".equals(name);
    }

    private static Object scalar(JsonValue v, String nodeId) {
        if (v.isString()) return v.asString();
        if (v.isNumber()) {
            String raw = v.asString();
            return raw.contains(".") || raw.contains("e") || raw.contains("E") ? (Object) v.asDouble() : v.asInt();
        }
        if (v.isBoolean()) return v.asBoolean();
        if (v.isArray()) {
            if (!"items".equals(v.name)) throw new UiException("Array no admitido en la prop '" + v.name + "' de '" + nodeId + "'");
            String[] items = new String[v.size];
            int i = 0;
            for (JsonValue item = v.child; item != null; item = item.next) {
                if (!item.isString()) throw new UiException("'items' de '" + nodeId + "' debe contener solo textos");
                items[i++] = item.asString();
            }
            return items;
        }
        throw new UiException("Valor no admitido en '" + v.name + "' de '" + nodeId + "'");
    }

    private static void validate(UiNode node, Set<String> ids) {
        if (!ids.add(node.id)) throw new UiException("id duplicado: '" + node.id + "'");
        if (node.component != null) return; // Las instancias se expanden al cargar.
        WidgetDef def = WidgetRegistry.lookup(node.type);
        if (def == null && !CustomWidgets.isAllowed(node.type))
            throw new UiException("Tipo de widget desconocido: '" + node.type + "' (nodo '" + node.id
                    + "'). Regístralo con WidgetRegistry.register antes de cargar.");
        if (def == null) { // Widget propio declarado: sin reglas de hijos conocidas.
            if (node.rows != null)
                for (java.util.List<UiNode> row : node.rows) for (UiNode child : row) validate(child, ids);
            if (node.children != null) for (UiNode child : node.children) validate(child, ids);
            return;
        }
        if (node.rows != null && !"Table".equals(node.type))
            throw new UiException("'rows' solo es válido en Table (nodo '" + node.id + "')");
        if (node.children != null && "Table".equals(node.type))
            throw new UiException("Table usa 'rows', no 'children' (nodo '" + node.id + "')");
        int childCount = node.rows == null ? (node.children == null ? 0 : node.children.size())
                : node.rows.stream().mapToInt(java.util.List::size).sum();
        switch (def.childRule) {
            case LEAF:
                if (childCount > 0) throw new UiException("El widget hoja '" + node.type + "' no admite hijos (nodo '" + node.id + "')");
                break;
            case EXACTLY_1:
                if (childCount != 1) throw new UiException("'" + node.type + "' admite exactamente 1 hijo (nodo '" + node.id + "')");
                break;
            case EXACTLY_2:
                if (childCount != 2) throw new UiException("'" + node.type + "' admite exactamente 2 hijos (nodo '" + node.id + "')");
                break;
            default: break;
        }
        if (node.rows != null)
            for (java.util.List<UiNode> row : node.rows) for (UiNode child : row) validate(child, ids);
        if (node.children != null) for (UiNode child : node.children) validate(child, ids);
    }

    private UiParser() {}
}
