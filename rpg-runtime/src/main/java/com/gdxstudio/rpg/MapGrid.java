package com.gdxstudio.rpg;

import java.util.HashSet;
import java.util.Set;

/** Rejilla de colisión de un mapa: gids bloqueados por propiedad o por capa. */
public final class MapGrid {
    private final int width;
    private final int height;
    private final int[][] gids;
    private final Set<Integer> blockedGids = new HashSet<>();

    public MapGrid(int width, int height, int[][] gids) {
        this.width = width;
        this.height = height;
        this.gids = gids;
    }

    public void blockGid(int gid) {
        blockedGids.add(gid);
    }

    public boolean isBlocked(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) return true;
        return blockedGids.contains(gids[y][x]);
    }

    /** Intenta mover una casilla en la dirección dada; devuelve la posición resultante. */
    public int[] tryMove(int x, int y, int dx, int dy) {
        int nextX = x + dx;
        int nextY = y + dy;
        return isBlocked(nextX, nextY) ? new int[]{x, y} : new int[]{nextX, nextY};
    }
}
