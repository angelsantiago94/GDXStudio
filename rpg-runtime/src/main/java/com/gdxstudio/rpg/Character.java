package com.gdxstudio.rpg;

/** Personaje en partida: estadísticas vivas, equipo y experiencia. */
public final class Character {
    public final String id;
    public int level;
    public int exp;
    public int hp;
    public final int maxHp;
    public final int baseAtk;
    public final int baseDef;
    public String weapon;
    public String armor;

    public Character(String id, int level, int hp, int atk, int def) {
        this.id = id;
        this.level = level;
        this.maxHp = hp;
        this.hp = hp;
        this.baseAtk = atk;
        this.baseDef = def;
    }

    public static Character fromDef(RpgTables.CharacterDef def) {
        Character character = new Character(def.id, def.level, def.hp, def.atk, def.def);
        character.weapon = def.weapon;
        character.armor = def.armor;
        return character;
    }

    public int atk(RpgTables tables) {
        int bonus = weapon != null && tables.items.containsKey(weapon)
                ? tables.items.get(weapon).power : 0;
        return baseAtk + bonus;
    }

    public int def(RpgTables tables) {
        int bonus = armor != null && tables.items.containsKey(armor)
                ? tables.items.get(armor).power : 0;
        return baseDef + bonus;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    /** Umbral de experiencia para subir de nivel: nivel × 100. */
    public static int expForNextLevel(int level) {
        return level * 100;
    }

    /** Añade experiencia; devuelve cuántos niveles subió (0 si ninguno). */
    public int gainExp(int amount) {
        exp += amount;
        int levels = 0;
        while (exp >= expForNextLevel(level)) {
            exp -= expForNextLevel(level);
            level++;
            levels++;
        }
        return levels;
    }
}
