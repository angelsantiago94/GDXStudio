package com.gdxstudio.rpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Combate por turnos de ejemplo (Fase 3), ampliable desde Java: el héroe
 * ataca con el arma o una habilidad; el enemigo ataca de vuelta. Daño:
 * max(1, poder × atacante / 10 − defensa).
 */
public final class Battle {
    public enum Outcome { ONGOING, VICTORY, DEFEAT, FLED }

    public static final class Combatant {
        public final String id;
        public int hp;
        public final int maxHp;
        public final int atk;
        public final int def;
        public final int exp;
        public final String[] skills;

        public Combatant(RpgTables.Enemy def) {
            this.id = def.id;
            this.maxHp = def.hp;
            this.hp = def.hp;
            this.atk = def.atk;
            this.def = def.def;
            this.exp = def.exp;
            this.skills = def.skills;
        }

        public boolean isAlive() {
            return hp > 0;
        }
    }

    private final RpgTables tables;
    private final List<Character> party;
    private final List<Combatant> enemies;
    private final Random random;
    private Outcome outcome = Outcome.ONGOING;
    private final List<String> log = new ArrayList<>();

    public Battle(RpgTables tables, List<Character> party, List<Combatant> enemies, long seed) {
        this.tables = tables;
        this.party = party;
        this.enemies = enemies;
        this.random = new Random(seed);
    }

    public Outcome outcome() {
        return outcome;
    }

    public List<String> log() {
        return log;
    }

    /** Turno del héroe: ataque básico (power 10) o habilidad por id. */
    public void heroAction(int heroIndex, String skillId) {
        if (outcome != Outcome.ONGOING) return;
        Character hero = party.get(heroIndex);
        if (!hero.isAlive()) return;
        int power = skillId == null ? 10 : tables.skills.get(skillId).power;
        Combatant target = firstAliveEnemy();
        if (target == null) return;
        int damage = Math.max(1, power * hero.atk(tables) / 10 - target.def);
        target.hp = Math.max(0, target.hp - damage);
        log.add(hero.id + " usa " + (skillId == null ? "ataque" : skillId)
                + " contra " + target.id + " (" + damage + ")");
        if (enemies.stream().noneMatch(Combatant::isAlive)) {
            outcome = Outcome.VICTORY;
            for (Character member : party)
                if (member.isAlive()) member.gainExp(enemies.stream().mapToInt(e -> e.exp).sum());
            log.add("¡Victoria!");
            return;
        }
        enemyTurn();
    }

    private void enemyTurn() {
        for (Combatant enemy : enemies) {
            if (!enemy.isAlive()) continue;
            List<Character> alive = new ArrayList<>();
            for (Character member : party) if (member.isAlive()) alive.add(member);
            if (alive.isEmpty()) {
                outcome = Outcome.DEFEAT;
                log.add("Derrota…");
                return;
            }
            Character target = alive.get(random.nextInt(alive.size()));
            int damage = Math.max(1, enemy.atk * 10 / 10 - target.def(tables));
            target.hp = Math.max(0, target.hp - damage);
            log.add(enemy.id + " ataca a " + target.id + " (" + damage + ")");
        }
    }

    /** Huir: 50 % de éxito (determinista con la semilla). */
    public void flee() {
        if (outcome != Outcome.ONGOING) return;
        if (random.nextBoolean()) {
            outcome = Outcome.FLED;
            log.add("Has huido.");
        } else {
            log.add("No puedes huir.");
            enemyTurn();
        }
    }

    private Combatant firstAliveEnemy() {
        return enemies.stream().filter(Combatant::isAlive).findFirst().orElse(null);
    }
}
