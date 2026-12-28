package com.gdxstudio.plugin.map;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import static org.junit.jupiter.api.Assertions.*;

class AutotilePainterTest {
    private static Element tilesetWithTerrain() throws Exception {
        TmxDocument doc = TmxDocument.parse("""
                <map version="1.10" orientation="orthogonal" width="1" height="1"
                     tilewidth="32" tileheight="32">
                  <tileset firstgid="1" name="t" tilewidth="32" tileheight="32" tilecount="4">
                    <terrain name="suelo" tile="0"/>
                    <tile id="0" terrain="----"/>
                    <tile id="1" terrain="----"/>
                    <tile id="2" terrain="0000"/>
                    <tile id="3" terrain="0-0-"/>
                  </tileset>
                </map>
                """);
        return doc.tilesets().get(0);
    }

    @Test
    void resolvesByEdgeMask() throws Exception {
        AutotilePainter painter = new AutotilePainter(tilesetWithTerrain());
        assertEquals(1, painter.firstGid());
        assertEquals(4, painter.resolve(0b0101, 99)); // arriba+abajo -> id 3
        assertEquals(3, painter.resolve(0b1111, 99)); // los 4 bordes -> id 2
        assertEquals(99, painter.resolve(0b0010, 99)); // sin variante: gid base
        assertTrue(painter.supports(2));
        assertFalse(painter.supports(0));
    }

    @Test
    void computesMaskFromNeighbors() {
        int[][] gids = {
                {0, 5, 0},
                {5, 5, 5},
                {0, 5, 0}};
        assertEquals(0b1111, AutotilePainter.maskAt(gids, 1, 1, 5));
        assertEquals(0b0010, AutotilePainter.maskAt(gids, 0, 1, 5)); // solo derecha
        assertEquals(0b0110, AutotilePainter.maskAt(gids, 0, 0, 5)); // derecha+abajo
    }
}
