package com.gdxstudio.rpg;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tablas de datos del juego (Fase 3): personajes, objetos, habilidades,
 * enemigos y zonas de encuentro, en un único JSON. La validación comprueba
 * que las referencias entre tablas existan.
 */
public final class RpgTables {
    public static final class Item {
        public final String id;
        public final String kind; // weapon, armor, heal, misc
        public final int power;

        Item(String id, String kind, int power) {
            this.id = id;
            this.kind = kind;
            this.power = power;
        }
    }

    public static final class Skill {
        public final String id;
        public final int power;

        Skill(String id, int power) {
            this.id = id;
            this.power = power;
        }
    }

    public static final class Enemy {
        public final String id;
        public final int level;
        public final int hp;
        public final int atk;
        public final int def;
        public final int exp;
        public final String[] skills;

        Enemy(String id, int level, int hp, int atk, int def, int exp, String[] skills) {
            this.id = id;
            this.level = level;
            this.hp = hp;
            this.atk = atk;
            this.def = def;
            this.exp = exp;
            this.skills = skills;
        }
    }

    public static final class CharacterDef {
        public final String id;
        public final int level;
        public final int hp;
        public final int atk;
        public final int def;
        public final String[] skills;
        public final String weapon;
        public final String armor;

        CharacterDef(String id, int level, int hp, int atk, int def, String[] skills,
                     String weapon, String armor) {
            this.id = id;
            this.level = level;
            this.hp = hp;
            this.atk = atk;
            this.def = def;
            this.skills = skills;
            this.weapon = weapon;
            this.armor = armor;
        }
    }

    public static final class Zone {
        public final String id;
        public final String map;
        public final String[] enemies;

        Zone(String id, String map, String[] enemies) {
            this.id = id;
            this.map = map;
            this.enemies = enemies;
        }
    }

    public final Map<String, Item> items = new LinkedHashMap<>();
    public final Map<String, Skill> skills = new LinkedHashMap<>();
    public final Map<String, Enemy> enemies = new LinkedHashMap<>();
    public final Map<String, CharacterDef> characters = new LinkedHashMap<>();
    public final Map<String, Zone> zones = new LinkedHashMap<>();

    public static RpgTables load(String json) {
        JsonValue root = new JsonReader().parse(json);
        RpgTables tables = new RpgTables();
        JsonValue items = root.get("items");
        if (items != null)
            for (JsonValue item = items.child; item != null; item = item.next)
                tables.items.put(item.getString("id"), new Item(item.getString("id"),
                        item.getString("kind", "misc"), item.getInt("power", 0)));
        JsonValue skillValues = root.get("skills");
        if (skillValues != null)
            for (JsonValue skill = skillValues.child; skill != null; skill = skill.next)
                tables.skills.put(skill.getString("id"),
                        new Skill(skill.getString("id"), skill.getInt("power", 10)));
        JsonValue enemyValues = root.get("enemies");
        if (enemyValues != null)
            for (JsonValue enemy : enemyValues)
                tables.enemies.put(enemy.getString("id"), new Enemy(enemy.getString("id"),
                        enemy.getInt("level", 1), enemy.getInt("hp", 10), enemy.getInt("atk", 5),
                        enemy.getInt("def", 1), enemy.getInt("exp", 10), stringArray(enemy.get("skills"))));
        JsonValue characterValues = root.get("characters");
        if (characterValues != null)
            for (JsonValue character : characterValues)
                tables.characters.put(character.getString("id"), new CharacterDef(character.getString("id"),
                        character.getInt("level", 1), character.getInt("hp", 20), character.getInt("atk", 8),
                        character.getInt("def", 3), stringArray(character.get("skills")),
                        character.getString("weapon", null), character.getString("armor", null)));
        JsonValue zoneValues = root.get("zones");
        if (zoneValues != null)
            for (JsonValue zone : zoneValues)
                tables.zones.put(zone.getString("id"),
                        new Zone(zone.getString("id"), zone.getString("map"), stringArray(zone.get("enemies"))));
        return tables;
    }

    private static String[] stringArray(JsonValue value) {
        if (value == null) return new String[0];
        List<String> result = new ArrayList<>();
        for (JsonValue child = value.child; child != null; child = child.next)
            if (child.isString()) result.add(child.asString());
        return result.toArray(new String[0]);
    }

    /** Referencias rotas entre tablas (vacío = válido). */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        for (CharacterDef character : characters.values()) {
            for (String skill : character.skills)
                if (!skills.containsKey(skill))
                    errors.add("Personaje '" + character.id + "' usa habilidad inexistente: " + skill);
            if (character.weapon != null && !items.containsKey(character.weapon))
                errors.add("Personaje '" + character.id + "' equipa arma inexistente: " + character.weapon);
            if (character.armor != null && !items.containsKey(character.armor))
                errors.add("Personaje '" + character.id + "' equipa armadura inexistente: " + character.armor);
        }
        for (Enemy enemy : enemies.values())
            for (String skill : enemy.skills)
                if (!skills.containsKey(skill))
                    errors.add("Enemigo '" + enemy.id + "' usa habilidad inexistente: " + skill);
        for (Zone zone : zones.values())
            for (String enemy : zone.enemies)
                if (!enemies.containsKey(enemy))
                    errors.add("Zona '" + zone.id + "' referencia enemigo inexistente: " + enemy);
        return errors;
    }
}
