package com.gdxstudio.runtime.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

/**
 * Arrastrar un actor con el puntero: al pulsar se captura el foco,
 * el actor se pone al frente y sigue al puntero hasta soltar.
 * Declarado en el .ui.json con la prop {@code "draggable": true};
 * las zonas de drop y la lógica de destino se resuelven en código
 * con {@code UiScreen.find(id, ...)}.
 *
 * <p>Limitación: dentro de un {@code Table} el layout reposiciona el
 * actor; úsalo en hijos directos de {@code Group}/{@code Stage}.</p>
 */
public final class DragActor extends InputListener {
    private float offsetX, offsetY;

    @Override
    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
        Actor actor = event.getListenerActor();
        offsetX = x;
        offsetY = y;
        if (actor.getParent() != null) actor.setZIndex(Integer.MAX_VALUE);
        return true; // el Stage captura el foco para recibir touchDragged/touchUp
    }

    @Override
    public void touchDragged(InputEvent event, float x, float y, int pointer) {
        Actor actor = event.getListenerActor();
        actor.moveBy(x - offsetX, y - offsetY);
        offsetX = x;
        offsetY = y;
    }
}
