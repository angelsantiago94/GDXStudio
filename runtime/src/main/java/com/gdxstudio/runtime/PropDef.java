package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Actor;

import java.util.function.BiConsumer;

/** Definición de una propiedad: tipo, valor por defecto y setter. */
public final class PropDef {
    public final Class<?> type;
    public final Object defaultValue;
    public final BiConsumer<Actor, Object> setter;

    public PropDef(Class<?> type, Object defaultValue, BiConsumer<Actor, Object> setter) {
        this.type = type;
        this.defaultValue = defaultValue;
        this.setter = setter;
    }
}
