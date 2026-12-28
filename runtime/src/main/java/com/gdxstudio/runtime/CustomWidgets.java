package com.gdxstudio.runtime;

import java.util.HashSet;
import java.util.Set;

/**
 * Widgets propios declarados por el juego en {@code assets/gdxstudio/widgets.json}
 * (E3). El editor acepta estos tipos; la vista previa los muestra como
 * marcadores y el juego registra la implementación real con
 * {@link WidgetRegistry#register}.
 */
public final class CustomWidgets {
    private static final Set<String> ALLOWED = new HashSet<>();

    public static void allow(String type) {
        ALLOWED.add(type);
    }

    public static boolean isAllowed(String type) {
        return ALLOWED.contains(type);
    }

    /** Carga el manifiesto desde el sistema de ficheros de libGDX si existe. */
    public static void loadFromAssets() {
        try {
            com.badlogic.gdx.files.FileHandle handle =
                    com.badlogic.gdx.Gdx.files.local("gdxstudio/widgets.json");
            if (!handle.exists()) return;
            com.badlogic.gdx.utils.JsonReader reader = new com.badlogic.gdx.utils.JsonReader();
            com.badlogic.gdx.utils.JsonValue root = reader.parse(handle);
            com.badlogic.gdx.utils.JsonValue types = root.get("types");
            if (types != null)
                for (com.badlogic.gdx.utils.JsonValue child = types.child; child != null; child = child.next)
                    if (child.isString()) allow(child.asString());
        } catch (Exception ignored) {
            // Sin Gdx.files (tests del plugin): el manifiesto se carga a mano.
        }
    }

    private CustomWidgets() {}
}
