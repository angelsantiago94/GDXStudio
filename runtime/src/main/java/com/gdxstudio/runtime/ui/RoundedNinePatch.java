package com.gdxstudio.runtime.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;

import java.util.HashMap;
import java.util.Map;

/**
 * Rectángulo redondeado blanco como NinePatch, cacheado por radio.
 * Las apps lo tiñen por estado (cara/sombra/borde) para construir
 * estilos de botón sin assets: el primitivo que usan tanto el
 * ejemplo de GdxStudio como Personatro (BalStickers.patch).
 */
public final class RoundedNinePatch {
    private static final Map<Integer, NinePatch> CACHE = new HashMap<>();

    private RoundedNinePatch() {}

    /** NinePatch blanco de radio {@code r} (mínimo 1), compartido. */
    public static synchronized NinePatch patch(int r) {
        r = Math.max(1, r);
        NinePatch cached = CACHE.get(r);
        if (cached != null) return cached;
        int s = 2 * r + 2;
        Pixmap p = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        p.setColor(0f, 0f, 0f, 0f);
        p.fill();
        p.setColor(Color.WHITE);
        p.fillRectangle(r, 0, s - 2 * r, s);
        p.fillRectangle(0, r, s, s - 2 * r);
        p.fillCircle(r, r, r);
        p.fillCircle(s - 1 - r, r, r);
        p.fillCircle(r, s - 1 - r, r);
        p.fillCircle(s - 1 - r, s - 1 - r, r);
        Texture t = new Texture(p);
        p.dispose();
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        NinePatch np = new NinePatch(new TextureRegion(t), r, r, r, r);
        CACHE.put(r, np);
        return np;
    }

    /** Drawable redondeado teñido con {@code color} (radio por defecto 12). */
    public static Drawable drawable(Color color) {
        return drawable(color, 12);
    }

    public static Drawable drawable(Color color, int radius) {
        return new NinePatchDrawable(patch(radius)).tint(color);
    }
}
