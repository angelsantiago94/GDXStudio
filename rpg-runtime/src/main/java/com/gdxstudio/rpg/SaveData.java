package com.gdxstudio.rpg;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Guardado de partida con versión del formato (Fase 3). */
public final class SaveData {
    public static final int CURRENT_VERSION = 1;

    public String map;
    public int x;
    public int y;
    public final Map<String, Object> variables = new LinkedHashMap<>();
    public final Map<String, Integer> inventory = new LinkedHashMap<>();
    public final List<Character> party = new ArrayList<>();

    public static SaveData capture(GameState state, List<Character> party, String map, int x, int y) {
        SaveData save = new SaveData();
        save.map = map;
        save.x = x;
        save.y = y;
        save.variables.putAll(state.variables());
        save.inventory.putAll(state.inventory());
        save.party.addAll(party);
        return save;
    }

    public String toJson() {
        StringBuilder out = new StringBuilder();
        out.append("{\n  \"version\": ").append(CURRENT_VERSION).append(",\n");
        out.append("  \"map\": \"").append(map).append("\", \"x\": ").append(x)
                .append(", \"y\": ").append(y).append(",\n");
        out.append("  \"variables\": {");
        boolean first = true;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            out.append(first ? " " : ", ").append("\"").append(entry.getKey()).append("\": ");
            out.append(entry.getValue() instanceof Number || entry.getValue() instanceof Boolean
                    ? entry.getValue() : "\"" + entry.getValue() + "\"");
            first = false;
        }
        out.append(" },\n  \"inventory\": {");
        first = true;
        for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
            out.append(first ? " " : ", ").append("\"").append(entry.getKey())
                    .append("\": ").append(entry.getValue());
            first = false;
        }
        out.append(" },\n  \"party\": [");
        for (int i = 0; i < party.size(); i++) {
            Character character = party.get(i);
            if (i > 0) out.append(", ");
            out.append("{ \"id\": \"").append(character.id).append("\", \"level\": ")
                    .append(character.level).append(", \"exp\": ").append(character.exp)
                    .append(", \"hp\": ").append(character.hp).append(", \"maxHp\": ")
                    .append(character.maxHp).append(", \"atk\": ").append(character.baseAtk)
                    .append(", \"def\": ").append(character.baseDef)
                    .append(", \"weapon\": ").append(quote(character.weapon))
                    .append(", \"armor\": ").append(quote(character.armor)).append(" }");
        }
        return out.append(" ]\n}").toString();
    }

    private static String quote(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    public static SaveData fromJson(String json) {
        JsonValue root = new JsonReader().parse(json);
        int version = root.getInt("version", 0);
        if (version != CURRENT_VERSION)
            throw new IllegalStateException("Versión de guardado no soportada: " + version
                    + " (esta versión lee " + CURRENT_VERSION + ")");
        SaveData save = new SaveData();
        save.map = root.getString("map", "");
        save.x = root.getInt("x", 0);
        save.y = root.getInt("y", 0);
        JsonValue vars = root.get("variables");
        if (vars != null)
            for (JsonValue child = vars.child; child != null; child = child.next)
                save.variables.put(child.name, child.isNumber() ? (Object) child.asInt()
                        : child.isBoolean() ? child.asBoolean() : child.asString());
        JsonValue items = root.get("inventory");
        if (items != null)
            for (JsonValue child = items.child; child != null; child = child.next)
                save.inventory.put(child.name, child.asInt());
        JsonValue party = root.get("party");
        if (party != null)
            for (JsonValue member = party.child; member != null; member = member.next) {
                Character character = new Character(member.getString("id"),
                        member.getInt("level", 1), member.getInt("maxHp", 20),
                        member.getInt("atk", 8), member.getInt("def", 3));
                character.exp = member.getInt("exp", 0);
                character.hp = member.getInt("hp", character.maxHp);
                character.weapon = member.getString("weapon", null);
                character.armor = member.getString("armor", null);
                save.party.add(character);
            }
        return save;
    }
}
