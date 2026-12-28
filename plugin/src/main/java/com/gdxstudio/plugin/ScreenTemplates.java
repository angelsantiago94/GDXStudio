package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Plantillas de pantallas listas para usar (C5). */
public final class ScreenTemplates {
    public static final Map<String, String> TEMPLATES = Map.of(
            "Menú principal", "main-menu",
            "Pausa", "pause",
            "Ajustes", "settings",
            "HUD", "hud",
            "Diálogo", "dialog");

    /** Copia la plantilla en {@code dir/<name>.ui.json} y la devuelve. */
    public static Path create(Path dir, String templateKey, String name) throws IOException {
        String resource = TEMPLATES.get(templateKey);
        if (resource == null) throw new IOException("Plantilla desconocida: " + templateKey);
        try (InputStream in = ScreenTemplates.class.getResourceAsStream("/templates/ui/" + resource + ".ui.json")) {
            if (in == null) throw new IOException("Plantilla no encontrada: " + resource);
            Files.createDirectories(dir);
            Path target = dir.resolve(name + ".ui.json");
            if (Files.exists(target)) throw new IOException("Ya existe: " + target.getFileName());
            Files.copy(in, target);
            UiParser.parse(Files.readString(target)); // Valida la plantilla.
            return target;
        }
    }

    public static List<String> names() {
        return List.copyOf(TEMPLATES.keySet());
    }

    private ScreenTemplates() {}
}
