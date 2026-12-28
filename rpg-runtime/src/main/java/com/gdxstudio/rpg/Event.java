package com.gdxstudio.rpg;

import java.util.Map;

/**
 * Evento de un objeto del mapa (Fase 2): NPC, puerta, cofre o aparición.
 * Las propiedades vienen del objeto Tiled; el ejecutor decide el efecto.
 */
public final class Event {
    public enum Kind { NPC, DOOR, CHEST, SPAWN }

    public final Kind kind;
    public final int tileX;
    public final int tileY;
    public final String dialog;
    public final String item;
    public final String requires;
    public final String targetMap;
    public final int targetX;
    public final int targetY;
    public final boolean once;

    private Event(Kind kind, int tileX, int tileY, String dialog, String item, String requires,
                  String targetMap, int targetX, int targetY, boolean once) {
        this.kind = kind;
        this.tileX = tileX;
        this.tileY = tileY;
        this.dialog = dialog;
        this.item = item;
        this.requires = requires;
        this.targetMap = targetMap;
        this.targetX = targetX;
        this.targetY = targetY;
        this.once = once;
    }

    public static Event fromProperties(Kind kind, int tileX, int tileY, Map<String, String> properties) {
        return new Event(kind, tileX, tileY,
                properties.get("dialog"), properties.get("item"), properties.get("requires"),
                properties.get("targetMap"),
                Integer.parseInt(properties.getOrDefault("targetX", "0")),
                Integer.parseInt(properties.getOrDefault("targetY", "0")),
                "1".equals(properties.get("once")) || "true".equalsIgnoreCase(properties.get("once")));
    }

    public static final class Result {
        public enum Action { DIALOG, GIVE_ITEM, TELEPORT, LOCKED, ALREADY_USED, NONE }

        public final Action action;
        public final String dialog;
        public final String item;
        public final String targetMap;
        public final int targetX;
        public final int targetY;

        private Result(Action action, String dialog, String item, String targetMap, int targetX, int targetY) {
            this.action = action;
            this.dialog = dialog;
            this.item = item;
            this.targetMap = targetMap;
            this.targetX = targetX;
            this.targetY = targetY;
        }

        static Result of(Action action) {
            return new Result(action, null, null, null, 0, 0);
        }
    }

    /** Ejecuta el evento contra el estado; los efectos secundarios quedan registrados. */
    public Result execute(GameState state) {
        String flagKey = "event:" + kind + ":" + tileX + ":" + tileY;
        if (once && state.hasFlag(flagKey)) return Result.of(Result.Action.ALREADY_USED);
        if (requires != null && !state.hasItem(requires)) return Result.of(Result.Action.LOCKED);
        switch (kind) {
            case NPC:
                if (dialog != null) {
                    if (once) state.setFlag(flagKey, true);
                    return new Result(Result.Action.DIALOG, dialog, null, null, 0, 0);
                }
                return Result.of(Result.Action.NONE);
            case DOOR:
                if (targetMap != null) {
                    if (once) state.setFlag(flagKey, true);
                    return new Result(Result.Action.TELEPORT, null, null, targetMap, targetX, targetY);
                }
                return Result.of(Result.Action.NONE);
            case CHEST:
                if (item != null) {
                    state.giveItem(item, 1);
                    if (once) state.setFlag(flagKey, true);
                    return new Result(Result.Action.GIVE_ITEM, null, item, null, 0, 0);
                }
                return Result.of(Result.Action.NONE);
            default:
                return Result.of(Result.Action.NONE);
        }
    }
}
