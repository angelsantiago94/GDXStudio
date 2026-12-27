package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Actor;

import java.util.LinkedHashMap;
import java.util.function.BiConsumer;

/** Definición completa de un widget registrado. */
public final class WidgetDef {
    public final String type;
    public final ChildRule childRule;
    public final LinkedHashMap<String, PropDef> props = new LinkedHashMap<>();
    public final WidgetFactory factory;

    public WidgetDef(String type, ChildRule childRule, WidgetFactory factory) {
        this.type = type;
        this.childRule = childRule;
        this.factory = factory;
    }

    public WidgetDef prop(String name, Class<?> type, Object def, BiConsumer<Actor, Object> setter) {
        props.put(name, new PropDef(type, def, setter));
        return this;
    }
}
