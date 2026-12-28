package com.gdxstudio.capture;

import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Migración asistida (1.3 F4): genera el Java que carga el .ui.json y
 * reenlaza los listeners por id, y muestra la diferencia antes de
 * aplicar nada. La lógica existente no se borra: el plan solo propone.
 */
public final class MigrationPlanner {
    private static final Set<String> INTERACTIVE =
            Set.of("TextButton", "CheckBox", "ImageButton", "SelectBox", "Slider");

    public static final class Plan {
        public final String newSource;
        public final String diff;
        /** Nodos interactivos sin binding declarado: quedan sin listener. */
        public final List<String> unboundIds;

        Plan(String newSource, String diff, List<String> unboundIds) {
            this.newSource = newSource;
            this.diff = diff;
            this.unboundIds = unboundIds;
        }
    }

    /** Propone la clase migrada para un documento importado. */
    public static Plan plan(String pkg, String className, String uiPath,
                            UiDocument doc, Map<String, String> bindings,
                            String oldSource) {
        List<String> unbound = new ArrayList<>();
        collectInteractive(doc.root, bindings, unbound);
        StringBuilder out = new StringBuilder();
        out.append("package ").append(pkg).append(";\n\n");
        out.append("import com.badlogic.gdx.Gdx;\n");
        out.append("import com.badlogic.gdx.scenes.scene2d.Actor;\n");
        out.append("import com.badlogic.gdx.scenes.scene2d.InputEvent;\n");
        out.append("import com.badlogic.gdx.scenes.scene2d.ui.Skin;\n");
        out.append("import com.badlogic.gdx.scenes.scene2d.ui.TextButton;\n");
        out.append("import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;\n");
        out.append("import com.gdxstudio.runtime.UiLoader;\n");
        out.append("import com.gdxstudio.runtime.UiScreen;\n\n");
        out.append("/** Generada por GdxStudio (1.3 F4): la interfaz vive en ").append(uiPath).append(". */\n");
        out.append("public class ").append(className).append(" {\n");
        out.append("    private final UiScreen screen;\n\n");
        out.append("    public ").append(className).append("(Skin skin) {\n");
        out.append("        screen = UiLoader.load(Gdx.files.internal(\"").append(uiPath).append("\"), skin);\n");
        out.append("        bindListeners();\n");
        out.append("    }\n\n");
        out.append("    public Actor root() { return screen.root(); }\n\n");
        out.append("    private void bindListeners() {\n");
        for (Map.Entry<String, String> binding : bindings.entrySet()) {
            out.append("        screen.find(\"").append(binding.getKey())
                    .append("\", TextButton.class).addListener(new ClickListener() {\n");
            out.append("            @Override public void clicked(InputEvent event, float x, float y) {\n");
            out.append("                ").append(binding.getValue()).append("();\n");
            out.append("            }\n");
            out.append("        });\n");
        }
        out.append("    }\n");
        out.append("}\n");
        return new Plan(out.toString(), diff(oldSource, out.toString()), unbound);
    }

    private static void collectInteractive(UiNode node, Map<String, String> bindings,
                                           List<String> unbound) {
        if (node == null) return;
        if (INTERACTIVE.contains(node.type) && !bindings.containsKey(node.id))
            unbound.add(node.id);
        if (node.rows != null)
            for (List<UiNode> row : node.rows)
                for (UiNode child : row) collectInteractive(child, bindings, unbound);
        if (node.children != null)
            for (UiNode child : node.children) collectInteractive(child, bindings, unbound);
    }

    /** Diff unificado sencillo (LCS por líneas) para revisar antes de aplicar. */
    public static String diff(String oldSource, String newSource) {
        String[] a = oldSource.split("\n", -1);
        String[] b = newSource.split("\n", -1);
        int[][] lcs = new int[a.length + 1][b.length + 1];
        for (int i = a.length - 1; i >= 0; i--)
            for (int j = b.length - 1; j >= 0; j--)
                lcs[i][j] = a[i].equals(b[j]) ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
        StringBuilder out = new StringBuilder("--- original\n+++ migrado\n");
        int i = 0, j = 0;
        while (i < a.length && j < b.length) {
            if (a[i].equals(b[j])) {
                out.append(" ").append(a[i]).append('\n');
                i++;
                j++;
            } else if (lcs[i + 1][j] >= lcs[i][j + 1]) {
                out.append("-").append(a[i]).append('\n');
                i++;
            } else {
                out.append("+").append(b[j]).append('\n');
                j++;
            }
        }
        while (i < a.length) out.append("-").append(a[i++]).append('\n');
        while (j < b.length) out.append("+").append(b[j++]).append('\n');
        return out.toString();
    }
}
