package com.gdxstudio.runtime;

import com.badlogic.gdx.utils.JsonValue;

import java.util.LinkedHashMap;

/** Documento .ui.json en memoria: cabecera + raíz del árbol de nodos. */
public final class UiDocument {
    public int version = 1;
    public String viewportType = "extend";
    public int viewportWidth = 1280;
    public int viewportHeight = 720;
    public String skin;
    public UiNode root;
    /** Campos desconocidos de nivel superior, conservados al guardar. */
    public final LinkedHashMap<String, JsonValue> extra = new LinkedHashMap<>();
}
