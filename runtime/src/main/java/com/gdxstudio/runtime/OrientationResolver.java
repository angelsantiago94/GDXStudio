package com.gdxstudio.runtime;

/** Aplica los ajustes de orientación a los nodos (B3): las props de la
 *  orientación activa sobrescriben las de {@code props}. */
public final class OrientationResolver {
    public static String of(int width, int height) {
        return width < height ? "portrait" : "landscape";
    }

    public static void apply(UiNode node, String orientation) {
        if (node.orientation != null && node.orientation.containsKey(orientation))
            node.props.putAll(node.orientation.get(orientation));
        if (node.rows != null)
            for (java.util.List<UiNode> row : node.rows)
                for (UiNode child : row) apply(child, orientation);
        if (node.children != null)
            for (UiNode child : node.children) apply(child, orientation);
    }

    private OrientationResolver() {}
}
