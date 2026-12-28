package com.gdxstudio.runtime;

/**
 * Valores ficticios para la vista previa (C2): textos largos, listas de
 * ejemplo y barras a media carga. Solo se aplican en el editor; el juego
 * nunca los ve.
 */
public final class TestData {
    public static final String LONG_TEXT =
            "Texto de prueba deliberadamente largo para comprobar que los widgets "
            + "recortan, envuelven o muestran correctamente el contenido.";

    public static void apply(UiNode node) {
        if ("Label".equals(node.type) || "TextButton".equals(node.type) || "TextField".equals(node.type)) {
            node.props.put("text", LONG_TEXT);
        } else if ("List".equals(node.type)) {
            node.props.put("items",
                    new String[]{"Elemento de prueba 1", "Elemento de prueba 2", "Elemento de prueba 3"});
        } else if ("ProgressBar".equals(node.type) || "Slider".equals(node.type)) {
            node.props.put("value", 0.65);
        }
        if (node.rows != null)
            for (java.util.List<UiNode> row : node.rows)
                for (UiNode child : row) apply(child);
        if (node.children != null)
            for (UiNode child : node.children) apply(child);
    }

    private TestData() {}
}
