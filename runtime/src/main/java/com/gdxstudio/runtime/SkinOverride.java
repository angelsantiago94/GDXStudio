package com.gdxstudio.runtime;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Personalización básica de la skin de vista previa (E5): colores y tamaño
 * de fuente en {@code assets/gdxstudio/skin.json}.
 */
public final class SkinOverride {
    public String fontColor = "#1a1a26";
    public String buttonUp = "#d9d9eb";
    public String buttonDown = "#8c8ca6";
    public int fontSize = 24;

    /** Convierte "#rrggbb" a {r, g, b} en 0..1. */
    public static float[] fromHex(String hex) {
        String value = hex.startsWith("#") ? hex.substring(1) : hex;
        if (value.length() != 6) throw new UiException("Color inválido: '" + hex + "' (se espera #rrggbb)");
        try {
            return new float[]{
                    Integer.parseInt(value.substring(0, 2), 16) / 255f,
                    Integer.parseInt(value.substring(2, 4), 16) / 255f,
                    Integer.parseInt(value.substring(4, 6), 16) / 255f};
        } catch (NumberFormatException e) {
            throw new UiException("Color inválido: '" + hex + "'");
        }
    }

    public static SkinOverride fromJson(String json) {
        com.badlogic.gdx.utils.JsonReader reader = new com.badlogic.gdx.utils.JsonReader();
        com.badlogic.gdx.utils.JsonValue root = reader.parse(json);
        SkinOverride override = new SkinOverride();
        if (root.getString("fontColor", null) != null) override.fontColor = root.getString("fontColor");
        if (root.getString("buttonUp", null) != null) override.buttonUp = root.getString("buttonUp");
        if (root.getString("buttonDown", null) != null) override.buttonDown = root.getString("buttonDown");
        override.fontSize = root.getInt("fontSize", override.fontSize);
        return override;
    }

    public String toJson() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("fontColor", fontColor);
        values.put("buttonUp", buttonUp);
        values.put("buttonDown", buttonDown);
        values.put("fontSize", fontSize);
        StringBuilder out = new StringBuilder("{\n");
        boolean first = true;
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            out.append(first ? "  " : ",\n  ").append("\"").append(entry.getKey()).append("\": ");
            out.append(entry.getValue() instanceof Number ? entry.getValue() : "\"" + entry.getValue() + "\"");
            first = false;
        }
        return out.append("\n}").toString();
    }

    public static SkinOverride loadFromAssets() {
        try {
            com.badlogic.gdx.files.FileHandle handle =
                    com.badlogic.gdx.Gdx.files.local("gdxstudio/skin.json");
            if (handle.exists()) return fromJson(handle.readString());
        } catch (Exception ignored) {
            // Sin Gdx.files: skin por defecto.
        }
        return new SkinOverride();
    }

    public SkinOverride() {}
}
