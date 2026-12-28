package com.gdxstudio.rpg;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RpgCoreTest {
    @Test
    void gameStateTracksItemsAndFlags() {
        GameState state = new GameState();
        assertFalse(state.hasItem("llave"));
        state.giveItem("llave", 1);
        assertTrue(state.hasItem("llave"));
        state.setFlag("puertaAbierta", true);
        assertTrue(state.hasFlag("puertaAbierta"));
        state.setVar("nivel", 3);
        assertEquals(3, state.getVar("nivel"));
    }

    @Test
    void dialogRunnerRespectsConditions() {
        DialogScript script = DialogScript.parse("""
                { "id": "npc1", "lines": [
                    { "speaker": "Anciano", "text": "@hola" },
                    { "speaker": "", "text": "@que_haces" }
                ], "options": [
                    { "label": "@pedir_llave", "condition": "not:has:llave", "goto": "dar_llave" },
                    { "label": "@gracias", "condition": "has:llave", "goto": null }
                ] }
                """);
        GameState state = new GameState();
        DialogScript.Runner runner = new DialogScript.Runner(script);
        assertTrue(runner.hasNext());
        assertEquals("Anciano", runner.current().speaker);
        runner.advance();
        assertEquals("dar_llave", runner.choose(0, state));
        state.giveItem("llave", 1);
        assertThrows(IllegalStateException.class, () -> runner.choose(0, state));
        assertNull(runner.choose(1, state));
    }

    @Test
    void gridBlocksWallsAndEdges() {
        int[][] gids = {
                {1, 1, 1},
                {1, 2, 1},
                {1, 1, 1}};
        MapGrid grid = new MapGrid(3, 3, gids);
        grid.blockGid(2);
        assertArrayEquals(new int[]{1, 0}, grid.tryMove(0, 0, 1, 0));
        assertArrayEquals(new int[]{1, 0}, grid.tryMove(1, 0, 0, 1)); // pared central
        assertArrayEquals(new int[]{0, 0}, grid.tryMove(0, 0, -1, 0)); // borde
    }

    @Test
    void npcGivesItemOnceAndDoorRequiresIt() {
        GameState state = new GameState();
        Event npc = Event.fromProperties(Event.Kind.NPC, 1, 1,
                Map.of("dialog", "npc1", "item", "llave", "once", "1"));
        assertEquals(Event.Result.Action.DIALOG, npc.execute(state).action);
        assertEquals(Event.Result.Action.ALREADY_USED, npc.execute(state).action);

        Event door = Event.fromProperties(Event.Kind.DOOR, 2, 2,
                Map.of("requires", "llave", "targetMap", "ruta1", "targetX", "5", "targetY", "5"));
        assertEquals(Event.Result.Action.LOCKED, door.execute(state).action);
        state.giveItem("llave", 1);
        Event.Result result = door.execute(state);
        assertEquals(Event.Result.Action.TELEPORT, result.action);
        assertEquals("ruta1", result.targetMap);
        assertEquals(5, result.targetX);
    }

    @Test
    void chestGivesItemOnce() {
        GameState state = new GameState();
        Event chest = Event.fromProperties(Event.Kind.CHEST, 3, 3,
                Map.of("item", "pocion", "once", "true"));
        assertEquals(Event.Result.Action.GIVE_ITEM, chest.execute(state).action);
        assertEquals(1, state.itemCount("pocion"));
        assertEquals(Event.Result.Action.ALREADY_USED, chest.execute(state).action);
    }
}
