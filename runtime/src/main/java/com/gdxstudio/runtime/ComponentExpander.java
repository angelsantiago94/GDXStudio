package com.gdxstudio.runtime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Expande las instancias de componentes en nodos concretos (B1). Los ids
 * internos se nombran {@code <instancia>.<idInterno>} para evitar colisiones
 * y las props de la instancia sobrescriben las de la raíz del componente.
 * shortcut: solo se sobrescriben props de la raíz; los hijos no admiten overrides.
 */
public final class ComponentExpander {
    public static UiDocument expand(UiDocument doc) {
        Map<String, UiComponent> byName = new HashMap<>();
        for (UiComponent component : doc.components) byName.put(component.name, component);
        UiDocument expanded = new UiDocument();
        expanded.version = doc.version;
        expanded.viewportType = doc.viewportType;
        expanded.viewportWidth = doc.viewportWidth;
        expanded.viewportHeight = doc.viewportHeight;
        expanded.skin = doc.skin;
        expanded.i18n = doc.i18n;
        expanded.root = expandNode(doc.root, byName, new HashSet<>());
        return expanded;
    }

    private static UiNode expandNode(UiNode node, Map<String, UiComponent> byName, Set<String> stack) {
        if (node.component == null) {
            UiNode copy = copy(node);
            if (node.rows != null) {
                copy.rows = new ArrayList<>();
                for (List<UiNode> row : node.rows) {
                    List<UiNode> expandedRow = new ArrayList<>();
                    for (UiNode child : row) expandedRow.add(expandNode(child, byName, stack));
                    copy.rows.add(expandedRow);
                }
            }
            if (node.children != null) {
                copy.children = new ArrayList<>();
                for (UiNode child : node.children) copy.children.add(expandNode(child, byName, stack));
            }
            return copy;
        }
        UiComponent component = byName.get(node.component);
        if (component == null) throw new UiException("Componente desconocido: '" + node.component + "' (nodo '" + node.id + "')");
        if (!stack.add(node.component))
            throw new UiException("Referencia circular de componentes: '" + node.component + "'");
        try {
            UiNode root = expandNode(component.root, byName, stack);
            root.id = node.id;
            root.props.putAll(node.props); // La instancia sobrescribe la raíz.
            namespace(root, node.id);
            return root;
        } finally {
            stack.remove(node.component);
        }
    }

    /** Nombra los ids descendientes como {@code <instancia>.<id>}. */
    private static void namespace(UiNode node, String instanceId) {
        if (node.rows != null)
            for (List<UiNode> row : node.rows)
                for (UiNode child : row) {
                    child.id = instanceId + "." + child.id;
                    namespace(child, instanceId);
                }
        if (node.children != null)
            for (UiNode child : node.children) {
                child.id = instanceId + "." + child.id;
                namespace(child, instanceId);
            }
    }

    private static UiNode copy(UiNode node) {
        UiNode copy = new UiNode();
        copy.type = node.type;
        copy.id = node.id;
        copy.component = node.component;
        copy.props.putAll(node.props);
        if (node.cell != null) copy.cell = new LinkedHashMap<>(node.cell);
        if (node.orientation != null) {
            copy.orientation = new LinkedHashMap<>();
            for (Map.Entry<String, LinkedHashMap<String, Object>> entry : node.orientation.entrySet())
                copy.orientation.put(entry.getKey(), new LinkedHashMap<>(entry.getValue()));
        }
        if (node.animations != null) {
            copy.animations = new ArrayList<>();
            for (UiAnimation animation : node.animations) {
                UiAnimation copyAnimation = new UiAnimation();
                copyAnimation.type = animation.type;
                copyAnimation.duration = animation.duration;
                copyAnimation.delay = animation.delay;
                copyAnimation.params.putAll(animation.params);
                copy.animations.add(copyAnimation);
            }
        }
        copy.extra.putAll(node.extra);
        return copy;
    }

    private ComponentExpander() {}
}
