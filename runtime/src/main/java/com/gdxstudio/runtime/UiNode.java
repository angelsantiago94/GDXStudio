package com.gdxstudio.runtime;

import com.badlogic.gdx.utils.JsonValue;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * Nodo del documento en memoria, independiente de los actores de Scene2D.
 * Las Table usan {@link #rows}; el resto de contenedores, {@link #children}.
 */
public final class UiNode {
    public String type;
    public String id;
    /** Nombre del componente instanciado (v2); si está, {@code type} puede omitirse. */
    public String component;
    /** Ajustes por orientación (v2): "portrait"/"landscape" -> props sobrescritas. */
    public LinkedHashMap<String, LinkedHashMap<String, Object>> orientation;
    /** Animaciones declaradas (v3). */
    public java.util.List<UiAnimation> animations;
    /** Propiedades escalares (String, Integer, Double, Boolean) o String[] para items. */
    public final LinkedHashMap<String, Object> props = new LinkedHashMap<>();
    public List<List<UiNode>> rows;
    public List<UiNode> children;
    /** Propiedades de la celda (solo en nodos dentro de una fila de Table). */
    public LinkedHashMap<String, Object> cell;
    /** Campos desconocidos, conservados tal cual al volver a guardar. */
    public final LinkedHashMap<String, JsonValue> extra = new LinkedHashMap<>();
}
