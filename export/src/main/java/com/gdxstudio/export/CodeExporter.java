package com.gdxstudio.export;

import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiException;
import com.gdxstudio.runtime.UiNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Exporta un .ui.json a una clase Java generada: un campo por cada {@code id}
 * y un método {@code bind} que los enlaza con {@code UiScreen.find}. La clase
 * se marca como generada y nunca sobrescribe un archivo existente.
 */
public final class CodeExporter {
    private static final Map<String, String> JAVA_TYPES = new LinkedHashMap<>();

    static {
        for (String type : new String[]{"Table", "Stack", "Container", "ScrollPane", "SplitPane", "Window",
                "Label", "TextButton", "ImageButton", "Image", "CheckBox", "TextField", "TextArea",
                "Slider", "ProgressBar", "SelectBox", "List"}) {
            JAVA_TYPES.put(type, type);
        }
    }

    /** Genera el código fuente de la clase para el documento. */
    public static String export(UiDocument doc, String packageName, String className) {
        List<UiNode> nodes = new ArrayList<>();
        collect(doc.root, nodes);
        StringBuilder out = new StringBuilder();
        out.append("// Generado por GdxStudio — no editar a mano.\n");
        out.append("package ").append(packageName).append(";\n\n");
        out.append("import com.badlogic.gdx.scenes.scene2d.Actor;\n");
        out.append("import com.badlogic.gdx.scenes.scene2d.ui.*;\n");
        out.append("import com.gdxstudio.runtime.UiScreen;\n\n");
        out.append("public final class ").append(className).append(" {\n");
        for (UiNode node : nodes) {
            out.append("    public ").append(javaType(node.type)).append(' ')
                    .append(fieldName(node.id)).append(";\n");
        }
        out.append("\n    public void bind(UiScreen screen) {\n");
        for (UiNode node : nodes) {
            out.append("        ").append(fieldName(node.id)).append(" = screen.find(\"")
                    .append(node.id).append("\", ").append(javaType(node.type)).append(".class);\n");
        }
        out.append("    }\n}\n");
        return out.toString();
    }

    /** Escribe la clase en {@code target}; falla si el archivo ya existe. */
    public static void exportToFile(UiDocument doc, String packageName, Path target) throws IOException {
        String className = target.getFileName().toString().replaceFirst("\\.java$", "");
        try {
            Files.writeString(target, export(doc, packageName, className), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (java.nio.file.FileAlreadyExistsException e) {
            throw new UiException("No se sobrescribe un archivo existente: " + target);
        }
    }

    private static String javaType(String type) {
        return JAVA_TYPES.getOrDefault(type, "Actor");
    }

    private static String fieldName(String id) {
        StringBuilder name = new StringBuilder();
        for (char c : id.toCharArray()) name.append(Character.isJavaIdentifierPart(c) ? c : '_');
        if (name.length() == 0 || !Character.isJavaIdentifierStart(name.charAt(0)))
            name.insert(0, '_');
        return name.toString();
    }

    private static void collect(UiNode node, List<UiNode> out) {
        out.add(node);
        if (node.rows != null) for (List<UiNode> row : node.rows) for (UiNode child : row) collect(child, out);
        if (node.children != null) for (UiNode child : node.children) collect(child, out);
    }

    private CodeExporter() {}
}
