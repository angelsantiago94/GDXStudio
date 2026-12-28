package com.gdxstudio.plugin.map;

import org.w3c.dom.Element;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pintura con autotiles por terreno (Fase 1).
 *
 * shortcut: usa la máscara de 4 bordes (16 variantes) en lugar de la tabla
 * de 47 tiles de Tiled: no distingue esquinas cóncavas. Mejorar cuando un
 * tileset real lo exija.
 */
public final class AutotilePainter {
    /** gid por máscara de bordes (bit 0=arriba, 1=derecha, 2=abajo, 3=izquierda). */
    private final Map<Integer, Integer> byMask = new HashMap<>();
    private final int firstGid;

    public AutotilePainter(Element tileset) {
        this.firstGid = Integer.parseInt(tileset.getAttribute("firstgid"));
        for (Element tile : TmxDocument.children(tileset, "tile")) {
            String terrain = tile.getAttribute("terrain");
            if (terrain.length() != 4) continue;
            int mask = 0;
            for (int i = 0; i < 4; i++)
                if (!terrain.substring(i, i + 1).equals("-") && !terrain.substring(i, i + 1).isEmpty())
                    mask |= 1 << i;
            byMask.putIfAbsent(mask, firstGid + Integer.parseInt(tile.getAttribute("id")));
        }
    }

    public boolean supports(int gid) {
        return gid >= firstGid && !byMask.isEmpty();
    }

    /** gid que corresponde a la máscara de bordes dada (o el gid base si no hay variante). */
    public int resolve(int mask, int fallbackGid) {
        return byMask.getOrDefault(mask, fallbackGid);
    }

    /** Máscara de bordes de la casilla (x, y) según si los vecinos comparten el gid. */
    public static int maskAt(int[][] gids, int x, int y, int gid) {
        int mask = 0;
        if (y > 0 && gids[y - 1][x] == gid) mask |= 1;          // arriba
        if (x + 1 < gids[y].length && gids[y][x + 1] == gid) mask |= 2; // derecha
        if (y + 1 < gids.length && gids[y + 1][x] == gid) mask |= 4;    // abajo
        if (x > 0 && gids[y][x - 1] == gid) mask |= 8;          // izquierda
        return mask;
    }

    public static List<Element> terrainTilesets(TmxDocument document) {
        return document.tilesets().stream()
                .filter(ts -> !TmxDocument.children(ts, "terrain").isEmpty())
                .toList();
    }

    public int firstGid() {
        return firstGid;
    }
}
