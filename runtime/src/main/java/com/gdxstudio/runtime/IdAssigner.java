package com.gdxstudio.runtime;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;

/**
 * Asigna ids claros a los nodos capturados (1.3 F3): el nombre del actor
 * si lo tiene; si no, prefijo por tipo + texto legible cuando exista
 * (p. ej. un TextButton «Jugar» → {@code btn_jugar}).
 */
public final class IdAssigner {
    private static final Map<String, String> PREFIX = new java.util.HashMap<>();

    static {
        PREFIX.put("TextButton", "btn");
        PREFIX.put("CheckBox", "chk");
        PREFIX.put("Label", "lbl");
        PREFIX.put("TextField", "txt");
        PREFIX.put("TextArea", "txt");
        PREFIX.put("Slider", "sld");
        PREFIX.put("ProgressBar", "bar");
        PREFIX.put("SelectBox", "sel");
        PREFIX.put("List", "lst");
        PREFIX.put("Table", "tbl");
        PREFIX.put("Window", "win");
        PREFIX.put("Image", "img");
        PREFIX.put("ImageButton", "imgbtn");
    }

    /** Devuelve el id base (sin desduplicar) para un tipo y un texto opcional. */
    public static String baseId(String type, String text) {
        String prefix = PREFIX.getOrDefault(type, type.toLowerCase(Locale.ROOT));
        String slug = text == null ? "" : slugify(text);
        return slug.isEmpty() ? prefix : prefix + "_" + slug;
    }

    static String slugify(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String slug = normalized.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (slug.length() > 24) slug = slug.substring(0, 24).replaceAll("_+$", "");
        return slug;
    }
}
