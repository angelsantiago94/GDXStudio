package com.gdxstudio.plugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Plantillas Java para ApplicationListener, Screen y actores (RF-25). */
public final class TemplateLibrary {
    public enum Kind {
        APPLICATION_LISTENER("ApplicationListener"),
        SCREEN("Screen"),
        ACTOR("Actor");

        final String resource;

        Kind(String resource) {
            this.resource = resource;
        }
    }

    /** Genera el fichero en {@code core/src/main/java/<paquete>/<className>.java}. */
    public static Path create(Path projectRoot, Kind kind, String packageName, String className)
            throws IOException {
        String template = load(kind);
        String content = template
                .replace("{{package}}", packageName)
                .replace("{{className}}", className);
        Path target = projectRoot.resolve("core/src/main/java")
                .resolve(packageName.replace('.', '/'))
                .resolve(className + ".java");
        Files.createDirectories(target.getParent());
        Files.writeString(target, content, StandardCharsets.UTF_8);
        return target;
    }

    public static String load(Kind kind) throws IOException {
        try (InputStream in = TemplateLibrary.class.getResourceAsStream(
                "/templates/" + kind.resource + ".java")) {
            if (in == null) throw new IOException("Plantilla no encontrada: " + kind.resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private TemplateLibrary() {}
}
