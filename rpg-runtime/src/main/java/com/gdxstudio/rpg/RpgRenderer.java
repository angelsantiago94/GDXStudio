package com.gdxstudio.rpg;

import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Render mínimo: mapa ortogonal + objetos ordenados por Y (el jugador va por su Y). */
public final class RpgRenderer {
    private final OrthogonalTiledMapRenderer renderer;

    public RpgRenderer(TiledMap map) {
        renderer = new OrthogonalTiledMapRenderer(map);
    }

    public void render(com.badlogic.gdx.graphics.OrthographicCamera camera) {
        renderer.setView(camera);
        renderer.render();
    }

    /** Orden de dibujo de los objetos de una capa por coordenada Y ascendente. */
    public static List<com.badlogic.gdx.maps.MapObject> sortedByY(
            com.badlogic.gdx.maps.MapObjects objects) {
        List<com.badlogic.gdx.maps.MapObject> result = new ArrayList<>();
        for (com.badlogic.gdx.maps.MapObject object : objects) result.add(object);
        result.sort(Comparator.comparingDouble(o -> {
            if (o instanceof com.badlogic.gdx.maps.objects.RectangleMapObject)
                return ((com.badlogic.gdx.maps.objects.RectangleMapObject) o).getRectangle().y;
            return 0;
        }));
        return result;
    }

    public void dispose() {
        renderer.dispose();
    }
}
