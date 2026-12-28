package com.gdxstudio.runtime;

import com.badlogic.gdx.utils.JsonValue;

import java.util.LinkedHashMap;

/** Documento .ui.json en memoria: cabecera + raíz del árbol de nodos. */
public final class UiDocument {
    public int version = 2;
    public String viewportType = "extend";
    public int viewportWidth = 1280;
    public int viewportHeight = 720;
    public String skin;
    public UiNode root;
    /** Componentes reutilizables definidos en el documento (v2). */
    public final java.util.List<UiComponent> components = new java.util.ArrayList<>();
    /** Traducciones por clave (v2); null si el documento no declara i18n. */
    public I18nData i18n;
    /** Campos desconocidos de nivel superior, conservados al guardar. */
    public final LinkedHashMap<String, JsonValue> extra = new LinkedHashMap<>();
}
