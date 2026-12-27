package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.List;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.SplitPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextArea;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Window;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** Regla de hijos permitidos para un widget. */
enum ChildRule { ANY, LEAF, EXACTLY_1, EXACTLY_2 }

/** Ayudante de construcción: skin y recursión sobre hijos. */
interface BuildHelper {
    Skin skin();

    Actor build(UiNode child);
}

/** Fábrica de actores a partir de un nodo. */
interface WidgetFactory {
    Actor create(UiNode node, BuildHelper helper);
}

/** Definición de una propiedad: tipo, valor por defecto y setter. */
final class PropDef {
    final Class<?> type;
    final Object defaultValue;
    final BiConsumer<Actor, Object> setter;

    PropDef(Class<?> type, Object defaultValue, BiConsumer<Actor, Object> setter) {
        this.type = type;
        this.defaultValue = defaultValue;
        this.setter = setter;
    }
}

/** Definición completa de un widget registrado. */
final class WidgetDef {
    final String type;
    final ChildRule childRule;
    final LinkedHashMap<String, PropDef> props = new LinkedHashMap<>();
    final WidgetFactory factory;

    WidgetDef(String type, ChildRule childRule, WidgetFactory factory) {
        this.type = type;
        this.childRule = childRule;
        this.factory = factory;
    }

    WidgetDef prop(String name, Class<?> type, Object def, BiConsumer<Actor, Object> setter) {
        props.put(name, new PropDef(type, def, setter));
        return this;
    }
}

/**
 * Registro único de widgets: propiedades, valores por defecto, hijos
 * permitidos y fábrica. Es la única fuente de verdad para el parser, el
 * serializador, el cargador y (en la fase 2) la paleta e inspector.
 */
public final class WidgetRegistry {
    private static final Map<String, WidgetDef> DEFS = new LinkedHashMap<>();

    static {
        // Contenedores
        def(new WidgetDef("Table", ChildRule.ANY, (node, h) -> {
            Table table = new Table(h.skin());
            for (java.util.List<UiNode> row : node.rows == null ? java.util.Collections.<java.util.List<UiNode>>emptyList() : node.rows) {
                table.row();
                for (UiNode child : row) {
                    Cell cell = table.add(h.build(child));
                    UiLoader.applyCell(cell, child.cell);
                }
            }
            return table;
        }).prop("fillParent", Boolean.class, false, (a, v) -> ((Table) a).setFillParent((Boolean) v)));

        def(new WidgetDef("Stack", ChildRule.ANY, (node, h) -> {
            Stack stack = new Stack();
            for (UiNode child : node.children) stack.add(h.build(child));
            return stack;
        }));

        def(new WidgetDef("Container", ChildRule.EXACTLY_1, (node, h) -> {
            Container<Actor> c = new Container<>();
            c.setActor(h.build(node.children.get(0)));
            return c;
        }));

        def(new WidgetDef("ScrollPane", ChildRule.EXACTLY_1, (node, h) ->
                new ScrollPane(h.build(node.children.get(0)), h.skin())));

        def(new WidgetDef("SplitPane", ChildRule.EXACTLY_2, (node, h) -> {
            boolean vertical = node.props.containsKey("vertical")
                    ? (Boolean) node.props.get("vertical") : true;
            return new SplitPane(h.build(node.children.get(0)), h.build(node.children.get(1)),
                    vertical, h.skin());
        }).prop("vertical", Boolean.class, true, (a, v) -> ((SplitPane) a).setVertical((Boolean) v)));

        def(new WidgetDef("Window", ChildRule.ANY, (node, h) -> {
            String title = node.props.containsKey("title") ? (String) node.props.get("title") : "";
            Window window = new Window(title, h.skin());
            for (UiNode child : node.children) window.add(h.build(child)).row();
            return window;
        }).prop("title", String.class, "", (a, v) -> ((Window) a).getTitleLabel().setText((String) v)));

        // Widgets hoja
        def(new WidgetDef("Label", ChildRule.LEAF, (node, h) -> new Label("", h.skin()))
                .prop("text", String.class, "", (a, v) -> ((Label) a).setText((String) v)));

        def(new WidgetDef("TextButton", ChildRule.LEAF, (node, h) -> new TextButton("", h.skin()))
                .prop("text", String.class, "", (a, v) -> ((TextButton) a).setText((String) v)));

        def(new WidgetDef("ImageButton", ChildRule.LEAF, (node, h) -> {
            String name = requireDrawable(node, h.skin());
            return new ImageButton(h.skin().getDrawable(name), h.skin().getDrawable(name),
                    h.skin().getDrawable(name));
        }).prop("name", String.class, null, (a, v) -> { /* fijado en la fábrica */ }));

        def(new WidgetDef("Image", ChildRule.LEAF, (node, h) ->
                new Image(h.skin().getDrawable(requireDrawable(node, h.skin()))))
                .prop("name", String.class, null, (a, v) -> { /* fijado en la fábrica */ }));

        def(new WidgetDef("CheckBox", ChildRule.LEAF, (node, h) -> new CheckBox("", h.skin()))
                .prop("text", String.class, "", (a, v) -> ((CheckBox) a).setText((String) v))
                .prop("checked", Boolean.class, false, (a, v) -> ((CheckBox) a).setChecked((Boolean) v)));

        def(new WidgetDef("TextField", ChildRule.LEAF, (node, h) -> new TextField("", h.skin()))
                .prop("text", String.class, "", (a, v) -> ((TextField) a).setText((String) v)));

        def(new WidgetDef("TextArea", ChildRule.LEAF, (node, h) -> new TextArea("", h.skin()))
                .prop("text", String.class, "", (a, v) -> ((TextArea) a).setText((String) v)));

        def(new WidgetDef("Slider", ChildRule.LEAF, (node, h) -> new Slider(
                num(node, "min", 0f), num(node, "max", 100f), num(node, "step", 1f), false, h.skin()))
                .prop("value", Number.class, 0, (a, v) -> ((Slider) a).setValue(((Number) v).floatValue()))
                .prop("min", Number.class, 0, (a, v) -> { /* aplicado en la fábrica vía setRange */ })
                .prop("max", Number.class, 100, (a, v) -> { /* aplicado en la fábrica vía setRange */ })
                .prop("step", Number.class, 1, (a, v) -> { /* aplicado en la fábrica vía setStepSize */ }));

        def(new WidgetDef("ProgressBar", ChildRule.LEAF, (node, h) ->
                new ProgressBar(num(node, "min", 0f), num(node, "max", 100f), 1f, false, h.skin()))
                .prop("value", Number.class, 0, (a, v) -> ((ProgressBar) a).setValue(((Number) v).floatValue()))
                .prop("min", Number.class, 0, (a, v) -> { /* aplicado en la fábrica vía setRange */ })
                .prop("max", Number.class, 100, (a, v) -> { /* aplicado en la fábrica vía setRange */ }));

        def(new WidgetDef("SelectBox", ChildRule.LEAF, (node, h) -> new SelectBox<String>(h.skin()))
                .prop("items", String[].class, new String[0],
                        (a, v) -> ((SelectBox) a).setItems((String[]) v))
                .prop("selectedIndex", Number.class, 0,
                        (a, v) -> ((SelectBox<?>) a).setSelectedIndex(((Number) v).intValue())));

        def(new WidgetDef("List", ChildRule.LEAF, (node, h) -> new List<String>(h.skin()))
                .prop("items", String[].class, new String[0],
                        (a, v) -> ((List) a).setItems((String[]) v)));
    }

    private static void def(WidgetDef def) {
        DEFS.put(def.type, def);
    }

    private static float num(UiNode node, String prop, float def) {
        Object v = node.props.get(prop);
        return v instanceof Number ? ((Number) v).floatValue() : def;
    }

    private static String requireDrawable(UiNode node, Skin skin) {
        Object name = node.props.get("name");
        if (name == null) throw new UiException("El nodo '" + node.id + "' (" + node.type + ") no tiene prop 'name'");
        if (skin.getDrawable((String) name) == null)
            throw new UiException("Drawable no encontrado en la skin: '" + name + "' (nodo '" + node.id + "')");
        return (String) name;
    }

    public static WidgetDef lookup(String type) {
        return DEFS.get(type);
    }

    public static boolean isKnown(String type) {
        return DEFS.containsKey(type);
    }

    public static Map<String, WidgetDef> all() {
        return DEFS;
    }

    private WidgetRegistry() {}
}
