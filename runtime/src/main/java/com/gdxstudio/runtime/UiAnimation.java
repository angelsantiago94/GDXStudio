package com.gdxstudio.runtime;

import java.util.LinkedHashMap;

/** Animación de un nodo (E1): una Action de Scene2D declarada en el formato. */
public final class UiAnimation {
    /** fadeIn, fadeOut, moveBy, moveTo, scaleTo, rotateTo. */
    public String type;
    public double duration = 0.5;
    public double delay;
    /** Parámetros según el tipo: dx, dy, x, y, scaleX, scaleY, rotation. */
    public final LinkedHashMap<String, Object> params = new LinkedHashMap<>();
}
