package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Actor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Pantalla construida desde un .ui.json: raíz, búsqueda por id y recarga. */
public final class UiScreen {
    private final Actor root;
    private final Map<String, Actor> byId;
    private final List<Consumer<UiScreen>> reloadHandlers = new ArrayList<>();
    private boolean hotReload;

    UiScreen(Actor root, Map<String, Actor> byId) {
        this.root = root;
        this.byId = byId;
    }

    public Actor root() {
        return root;
    }

    /** Busca un actor por id; error claro si no existe o el tipo no coincide. */
    public <T extends Actor> T find(String id, Class<T> type) {
        Actor actor = byId.get(id);
        if (actor == null) throw new UiException("No existe ningún nodo con id '" + id + "'");
        if (!type.isInstance(actor))
            throw new UiException("El nodo '" + id + "' es " + actor.getClass().getSimpleName()
                    + ", no " + type.getSimpleName());
        return type.cast(actor);
    }

    /** Actor asociado a un id, o null si no existe (sin lanzar). */
    public Actor findActor(String id) {
        return byId.get(id);
    }

    /** Id de un actor, o null si no pertenece a esta pantalla. */
    public String idOf(Actor actor) {
        for (Map.Entry<String, Actor> e : byId.entrySet())
            if (e.getValue() == actor) return e.getKey();
        return null;
    }

    /** Se ejecuta al cargar y tras cada recarga, para reenlazar listeners. */
    public void onReload(Consumer<UiScreen> handler) {
        reloadHandlers.add(handler);
        handler.accept(this);
    }

    /** Desactivada por defecto; la implementación llega en la fase 4. */
    public void enableHotReload(boolean enabled) {
        this.hotReload = enabled;
    }

    public boolean isHotReloadEnabled() {
        return hotReload;
    }

    void fireReload() {
        for (Consumer<UiScreen> handler : reloadHandlers) handler.accept(this);
    }

    Map<String, Actor> byId() {
        return byId;
    }
}
