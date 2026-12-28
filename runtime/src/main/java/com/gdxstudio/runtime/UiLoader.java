package com.gdxstudio.runtime;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import java.util.LinkedHashMap;
import java.util.Map;

/** Punto de entrada del runtime: parsea y construye pantallas desde .ui.json. */
public final class UiLoader {
    public static UiDocument parse(FileHandle file) {
        return UiParser.parse(file.readString());
    }

    public static UiScreen load(FileHandle file, Skin skin) {
        UiScreen screen = build(parse(file), skin);
        screen.setSource(file, skin, null);
        return screen;
    }

    /** Carga el Skin desde su fichero; el hot-reload también vigila ese fichero. */
    public static UiScreen load(FileHandle file, FileHandle skinFile) {
        Skin skin = new Skin(skinFile);
        UiScreen screen = build(parse(file), skin);
        screen.setSource(file, skin, skinFile);
        return screen;
    }

    public static UiScreen build(UiDocument doc, Skin skin) {
        return build(doc, skin, null, null, false);
    }

    /** Construye expandiendo componentes, resolviendo i18n y orientación. */
    public static UiScreen build(UiDocument doc, Skin skin, String locale, String orientation) {
        return build(doc, skin, locale, orientation, false);
    }

    public static UiScreen build(UiDocument doc, Skin skin, String locale, String orientation, boolean testData) {
        CustomWidgets.loadFromAssets();
        UiScreen screen = buildInternal(doc, skin, locale, orientation, testData);
        screen.fireReload();
        return screen;
    }

    static UiScreen buildInternal(UiDocument doc, Skin skin, String locale, String orientation) {
        return buildInternal(doc, skin, locale, orientation, false);
    }

    static UiScreen buildInternal(UiDocument doc, Skin skin, String locale, String orientation, boolean testData) {
        UiDocument expanded = ComponentExpander.expand(doc);
        if (orientation != null) OrientationResolver.apply(expanded.root, orientation);
        if (expanded.i18n != null && locale != null) resolveI18n(expanded.root, expanded.i18n, locale);
        if (testData) TestData.apply(expanded.root);
        Map<String, Actor> byId = new LinkedHashMap<>();
        BuildHelper helper = new BuildHelper() {
            @Override
            public Skin skin() {
                return skin;
            }

            @Override
            public Actor build(UiNode child) {
                return buildNode(child, this, byId);
            }
        };
        Actor root = buildNode(expanded.root, helper, byId);
        AnimationApplier.apply(expanded.root, byId);
        return new UiScreen(root, byId);
    }

    /** Sustituye valores "@clave" por el texto del locale (fallback: la clave). */
    private static void resolveI18n(UiNode node, I18nData i18n, String locale) {
        for (Map.Entry<String, Object> prop : node.props.entrySet()) {
            if (prop.getValue() instanceof String) {
                String text = (String) prop.getValue();
                if (text.startsWith("@")) {
                    String resolved = i18n.resolve(text.substring(1), locale);
                    prop.setValue(resolved == null ? text.substring(1) : resolved);
                }
            }
        }
        if (node.rows != null)
            for (java.util.List<UiNode> row : node.rows)
                for (UiNode child : row) resolveI18n(child, i18n, locale);
        if (node.children != null)
            for (UiNode child : node.children) resolveI18n(child, i18n, locale);
    }

    private static Actor buildNode(UiNode node, BuildHelper helper, Map<String, Actor> byId) {
        WidgetDef def = WidgetRegistry.lookup(node.type);
        if (def == null) {
            // Widget propio no registrado en este proceso: marcador en la vista previa.
            com.badlogic.gdx.scenes.scene2d.ui.Table placeholder =
                    new com.badlogic.gdx.scenes.scene2d.ui.Table(helper.skin());
            placeholder.add(new com.badlogic.gdx.scenes.scene2d.ui.Label(
                    "[" + node.type + "]", helper.skin()));
            byId.put(node.id, placeholder);
            return placeholder;
        }
        try {
            Actor actor = def.factory.create(node, helper);
            for (Map.Entry<String, PropDef> e : def.props.entrySet()) {
                if (node.props.containsKey(e.getKey()))
                    e.getValue().setter.accept(actor, node.props.get(e.getKey()));
            }
            if (node.props.containsKey("visible")) actor.setVisible((Boolean) node.props.get("visible"));
            if (node.props.containsKey("style")) applyStyle(actor, (String) node.props.get("style"), helper.skin());
            if (node.props.containsKey("fontScale"))
                applyFontScale(actor, ((Number) node.props.get("fontScale")).floatValue());
            if (Boolean.TRUE.equals(node.props.get("draggable")))
                actor.addListener(new com.gdxstudio.runtime.ui.DragActor());
            if (byId.put(node.id, actor) != null) throw new UiException("id duplicado: '" + node.id + "'");
            return actor;
        } catch (UiException e) {
            if (e.getMessage().startsWith("nodo '")) throw e;
            throw new UiException("nodo '" + node.id + "' (tipo '" + node.type + "'): " + e.getMessage(), e);
        } catch (RuntimeException e) {
            throw new UiException("nodo '" + node.id + "' (tipo '" + node.type + "'): " + e.getMessage(), e);
        }
    }

    /** Aplica la prop global {@code style}: nombre de estilo en la Skin. */
    static void applyStyle(Actor actor, String name, Skin skin) {
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Label)
            ((com.badlogic.gdx.scenes.scene2d.ui.Label) actor)
                    .setStyle(styleOf(skin, name, com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle.class));
        else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton)
            ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) actor)
                    .setStyle(styleOf(skin, name, com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle.class));
        else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.CheckBox)
            ((com.badlogic.gdx.scenes.scene2d.ui.CheckBox) actor)
                    .setStyle(styleOf(skin, name, com.badlogic.gdx.scenes.scene2d.ui.CheckBox.CheckBoxStyle.class));
        else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.TextField)
            ((com.badlogic.gdx.scenes.scene2d.ui.TextField) actor)
                    .setStyle(styleOf(skin, name, com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle.class));
        else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Slider)
            ((com.badlogic.gdx.scenes.scene2d.ui.Slider) actor)
                    .setStyle(styleOf(skin, name, com.badlogic.gdx.scenes.scene2d.ui.Slider.SliderStyle.class));
        else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.ProgressBar)
            ((com.badlogic.gdx.scenes.scene2d.ui.ProgressBar) actor)
                    .setStyle(styleOf(skin, name, com.badlogic.gdx.scenes.scene2d.ui.ProgressBar.ProgressBarStyle.class));
        else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Window)
            ((com.badlogic.gdx.scenes.scene2d.ui.Window) actor)
                    .setStyle(styleOf(skin, name, com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle.class));
        else throw new UiException("La prop 'style' no aplica a " + actor.getClass().getSimpleName());
    }

    /** shortcut: estilo nombrado ausente -> cae a 'default' (vista previa sin skin completa). */
    private static <T> T styleOf(Skin skin, String name, Class<T> type) {
        try {
            return skin.get(name, type);
        } catch (Exception missing) {
            return skin.get("default", type);
        }
    }

    /** Aplica la prop global {@code fontScale} a Label y TextButton. */
    static void applyFontScale(Actor actor, float scale) {
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Label)
            ((com.badlogic.gdx.scenes.scene2d.ui.Label) actor).setFontScale(scale);
        else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton)
            ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) actor).getLabel().setFontScale(scale);
        else throw new UiException("La prop 'fontScale' no aplica a " + actor.getClass().getSimpleName());
    }

    /** Aplica las propiedades de celda de un nodo hijo de Table. */
    static void applyCell(Cell cell, Map<String, Object> cellProps) {
        if (cell == null || cellProps == null) return;
        for (Map.Entry<String, Object> e : cellProps.entrySet()) {
            Object v = e.getValue();
            switch (e.getKey()) {
                case "width": cell.width(((Number) v).floatValue()); break;
                case "height": cell.height(((Number) v).floatValue()); break;
                case "pad": cell.pad(((Number) v).floatValue()); break;
                case "padTop": cell.padTop(((Number) v).floatValue()); break;
                case "padBottom": cell.padBottom(((Number) v).floatValue()); break;
                case "padLeft": cell.padLeft(((Number) v).floatValue()); break;
                case "padRight": cell.padRight(((Number) v).floatValue()); break;
                case "expandX": if ((Boolean) v) cell.expandX(); break;
                case "expandY": if ((Boolean) v) cell.expandY(); break;
                case "fillX": if ((Boolean) v) cell.fillX(); break;
                case "fillY": if ((Boolean) v) cell.fillY(); break;
                case "align": cell.align(((Number) v).intValue()); break;
                case "colspan": cell.colspan(((Number) v).intValue()); break;
                default: throw new UiException("Propiedad de celda desconocida: '" + e.getKey() + "'");
            }
        }
    }

    private UiLoader() {}
}
