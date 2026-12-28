package com.gdxstudio.rpg;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * Diálogo con opciones y condiciones (Fase 2). Las condiciones son
 * expresiones simples: {@code has:<item>}, {@code not:has:<item>} y
 * {@code var:<nombre>=<valor>}.
 */
public final class DialogScript {
    public static final class Line {
        public final String speaker;
        public final String text;

        Line(String speaker, String text) {
            this.speaker = speaker;
            this.text = text;
        }
    }

    public static final class Option {
        public final String label;
        public final String condition;
        public final String gotoId;

        Option(String label, String condition, String gotoId) {
            this.label = label;
            this.condition = condition;
            this.gotoId = gotoId;
        }

        public boolean enabled(GameState state) {
            return condition == null || Condition.eval(condition, state);
        }
    }

    public final String id;
    public final Line[] lines;
    public final Option[] options;

    private DialogScript(String id, Line[] lines, Option[] options) {
        this.id = id;
        this.lines = lines;
        this.options = options;
    }

    public static DialogScript parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        java.util.List<Line> lines = new java.util.ArrayList<>();
        JsonValue linesValue = root.get("lines");
        if (linesValue != null)
            for (JsonValue line = linesValue.child; line != null; line = line.next)
                lines.add(new Line(line.getString("speaker", ""), line.getString("text", "")));
        java.util.List<Option> options = new java.util.ArrayList<>();
        JsonValue optionsValue = root.get("options");
        if (optionsValue != null)
            for (JsonValue option = optionsValue.child; option != null; option = option.next)
                options.add(new Option(option.getString("label", ""), option.getString("condition", null),
                        option.getString("goto", null)));
        return new DialogScript(root.getString("id", ""), lines.toArray(new Line[0]),
                options.toArray(new Option[0]));
    }

    /** Máquina de estados de un diálogo: avanza líneas y elige opciones. */
    public static final class Runner {
        private final DialogScript script;
        private int index;

        public Runner(DialogScript script) {
            this.script = script;
        }

        public boolean hasNext() {
            return index < script.lines.length;
        }

        public Line current() {
            return index < script.lines.length ? script.lines[index] : null;
        }

        public void advance() {
            index++;
        }

        /** Elige una opción habilitada: devuelve el id de destino o null. */
        public String choose(int optionIndex, GameState state) {
            if (optionIndex < 0 || optionIndex >= script.options.length)
                throw new IllegalArgumentException("Opción fuera de rango: " + optionIndex);
            Option option = script.options[optionIndex];
            if (!option.enabled(state)) throw new IllegalStateException("Opción deshabilitada: " + option.label);
            return option.gotoId;
        }
    }

    static final class Condition {
        static boolean eval(String condition, GameState state) {
            if (condition.startsWith("not:")) return !eval(condition.substring(4), state);
            if (condition.startsWith("has:")) return state.hasItem(condition.substring(4));
            if (condition.startsWith("var:")) {
                String rest = condition.substring(4);
                int equals = rest.indexOf('=');
                if (equals < 0) return false;
                Object value = state.getVar(rest.substring(0, equals));
                return value != null && value.toString().equals(rest.substring(equals + 1));
            }
            return false;
        }
    }
}
