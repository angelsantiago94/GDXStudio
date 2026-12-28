package com.gdxstudio.rpg;

import java.util.LinkedHashMap;
import java.util.Map;

/** Estado mutable de la partida: variables, inventario y banderas. */
public final class GameState {
    private final Map<String, Object> variables = new LinkedHashMap<>();
    private final Map<String, Integer> inventory = new LinkedHashMap<>();

    public Map<String, Object> variables() {
        return variables;
    }

    public Map<String, Integer> inventory() {
        return inventory;
    }

    public Object getVar(String name) {
        return variables.get(name);
    }

    public void setVar(String name, Object value) {
        variables.put(name, value);
    }

    public boolean hasFlag(String name) {
        return Boolean.TRUE.equals(variables.get(name));
    }

    public void setFlag(String name, boolean value) {
        variables.put(name, value);
    }

    public int itemCount(String item) {
        return inventory.getOrDefault(item, 0);
    }

    public boolean hasItem(String item) {
        return itemCount(item) > 0;
    }

    public void giveItem(String item, int count) {
        inventory.put(item, itemCount(item) + count);
    }

    public void takeItem(String item, int count) {
        inventory.put(item, Math.max(0, itemCount(item) - count));
    }
}
