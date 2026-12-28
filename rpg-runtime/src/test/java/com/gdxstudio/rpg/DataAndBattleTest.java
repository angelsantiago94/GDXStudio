package com.gdxstudio.rpg;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataAndBattleTest {
    private static final String TABLES = """
            { "items": [
                { "id": "espada", "kind": "weapon", "power": 5 },
                { "id": "escudo", "kind": "armor", "power": 3 },
                { "id": "pocion", "kind": "heal", "power": 10 }
              ],
              "skills": [ { "id": "tajo", "power": 15 } ],
              "enemies": [ { "id": "slime", "level": 1, "hp": 12, "atk": 4, "def": 1,
                             "exp": 100, "skills": [ "tajo" ] } ],
              "characters": [ { "id": "heroe", "level": 1, "hp": 30, "atk": 10, "def": 3,
                                "skills": [ "tajo" ], "weapon": "espada", "armor": "escudo" } ],
              "zones": [ { "id": "ruta1", "map": "ruta1", "enemies": [ "slime" ] } ] }
            """;

    @Test
    void tablesLoadAndValidate() {
        RpgTables tables = RpgTables.load(TABLES);
        assertTrue(tables.validate().isEmpty(), String.join(", ", tables.validate()));
        assertEquals(5, tables.items.get("espada").power);
    }

    @Test
    void validationReportsBrokenReferences() {
        RpgTables tables = RpgTables.load(TABLES.replace(
                "\"skills\": [ \"tajo\" ], \"weapon\"", "\"skills\": [ \"inexistente\" ], \"weapon\""));
        assertFalse(tables.validate().isEmpty());
    }

    @Test
    void battleEndsInVictoryAndLevelsUp() {
        RpgTables tables = RpgTables.load(TABLES);
        Character hero = Character.fromDef(tables.characters.get("heroe"));
        assertEquals(15, hero.atk(tables)); // 10 base + 5 espada
        assertEquals(6, hero.def(tables));  // 3 base + 3 escudo
        Battle battle = new Battle(tables, List.of(hero),
                List.of(new Battle.Combatant(tables.enemies.get("slime"))), 42L);
        int guard = 0;
        while (battle.outcome() == Battle.Outcome.ONGOING && guard++ < 20)
            battle.heroAction(0, "tajo");
        assertEquals(Battle.Outcome.VICTORY, battle.outcome());
        assertEquals(2, hero.level); // 100 exp = umbral del nivel 1
    }

    @Test
    void saveRoundTripWithVersion() {
        GameState state = new GameState();
        state.setVar("nivel", 3);
        state.giveItem("pocion", 2);
        Character hero = new Character("heroe", 2, 30, 10, 3);
        hero.exp = 40;
        hero.hp = 25;
        SaveData save = SaveData.capture(state, List.of(hero), "pueblo", 2, 3);
        SaveData loaded = SaveData.fromJson(save.toJson());
        assertEquals("pueblo", loaded.map);
        assertEquals(2, loaded.x);
        assertEquals(3, loaded.y);
        assertEquals(3, loaded.variables.get("nivel"));
        assertEquals(2, loaded.inventory.get("pocion"));
        assertEquals(2, loaded.party.get(0).level);
        assertEquals(25, loaded.party.get(0).hp);
        assertThrows(IllegalStateException.class,
                () -> SaveData.fromJson(save.toJson().replace("\"version\": 1", "\"version\": 99")));
    }
}
