package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.SplitPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Window;

import java.util.ArrayList;
import java.util.List;

/**
 * Informe de importación (1.3 F2): todo lo que la captura no pudo
 * convertir queda clasificado, nada se omite en silencio. El dibujo
 * directo con SpriteBatch no es visible en el árbol de actores: se
 * detecta indirectamente por posicionamiento absoluto en Groups planos.
 */
public final class ImportReport {
    public enum Kind {
        /** Actor sin equivalente en WidgetRegistry. */
        CUSTOM_WIDGET,
        /** Hijo de un Group plano: posición y medidas calculadas en código. */
        ABSOLUTE_LAYOUT,
        /** Actor invisible: aparece según el estado de la aplicación. */
        HIDDEN_STATE,
        /** Image/ImageButton cuyo drawable no se puede nombrar desde la Skin. */
        UNNAMED_DRAWABLE,
        /** Estilo distinto del «default» de la Skin: creado en código. */
        STYLE_IN_CODE,
        /** El Stage tiene más de un actor raíz. */
        MULTIPLE_ROOTS
    }

    public static final class Entry {
        public final Kind kind;
        public final String path;
        public final String detail;

        Entry(Kind kind, String path, String detail) {
            this.kind = kind;
            this.path = path;
            this.detail = detail;
        }

        @Override
        public String toString() {
            return "[" + kind + "] " + path + ": " + detail;
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    private ImportReport() {}

    public List<Entry> entries() {
        return entries;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Analiza el Stage capturado; {@code skin} puede ser null (sin chequeo de estilos). */
    public static ImportReport analyze(Stage stage, Skin skin,
                                       StageCapture.CaptureResult capture) {
        ImportReport report = new ImportReport();
        for (String warning : capture.warnings) {
            if (warning.startsWith("El stage tiene"))
                report.entries.add(new Entry(Kind.MULTIPLE_ROOTS, "<stage>", warning));
            else if (warning.startsWith("Tipo no registrado"))
                report.entries.add(new Entry(Kind.CUSTOM_WIDGET, "<árbol>", warning));
            else if (warning.contains("no tiene actores"))
                report.entries.add(new Entry(Kind.MULTIPLE_ROOTS, "<stage>", warning));
        }
        if (stage.getActors().size > 0) report.walk(stage.getActors().get(0), skin, "");
        return report;
    }

    /** Analiza un actor raíz directamente (sin Stage; usado en tests). */
    static ImportReport analyzeRoot(Actor root, Skin skin,
                                    StageCapture.CaptureResult capture) {
        ImportReport report = new ImportReport();
        for (String warning : capture.warnings)
            if (warning.startsWith("Tipo no registrado"))
                report.entries.add(new Entry(Kind.CUSTOM_WIDGET, "<árbol>", warning));
        if (root != null) report.walk(root, skin, "");
        return report;
    }

    private void walk(Actor actor, Skin skin, String path) {
        String here = path.isEmpty() ? actor.getClass().getSimpleName()
                : path + "/" + actor.getClass().getSimpleName();
        if (!actor.isVisible())
            entries.add(new Entry(Kind.HIDDEN_STATE, here, "invisible al capturar"));
        if (actor instanceof Image || actor instanceof ImageButton)
            entries.add(new Entry(Kind.UNNAMED_DRAWABLE, here,
                    "drawable sin nombre de Skin (la captura no escribe 'name')"));
        checkStyle(actor, skin, here);
        if (actor instanceof Table && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Button)) {
            Table table = (Table) actor;
            for (com.badlogic.gdx.scenes.scene2d.ui.Cell<?> cell : table.getCells())
                if (cell.getActor() != null) walk(cell.getActor(), skin, here);
        } else if (isManagedContainer(actor)) {
            for (Actor child : ((Group) actor).getChildren()) walk(child, skin, here);
        } else if (actor instanceof Group && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Button)) {
            for (Actor child : ((Group) actor).getChildren()) {
                entries.add(new Entry(Kind.ABSOLUTE_LAYOUT, here + "/" + child.getClass().getSimpleName(),
                        "hijo de Group plano con posición/medidas propias"));
                walk(child, skin, here);
            }
        }
    }

    private static boolean isManagedContainer(Actor actor) {
        return actor instanceof Stack || actor instanceof ScrollPane
                || actor instanceof SplitPane || actor instanceof Window
                || actor.getClass().getName().startsWith("com.badlogic.gdx.scenes.scene2d.ui.Container");
    }

    private void checkStyle(Actor actor, Skin skin, String path) {
        if (skin == null) return;
        Object style = styleOf(actor);
        if (style == null) return;
        try {
            Object defaultStyle = skin.get("default", (Class<?>) style.getClass());
            if (style != defaultStyle)
                entries.add(new Entry(Kind.STYLE_IN_CODE, path,
                        "estilo " + style.getClass().getSimpleName() + " distinto del 'default'"));
        } catch (Exception ignored) {
            // Sin estilo 'default' en la Skin: no hay referencia para comparar.
        }
    }

    private static Object styleOf(Actor actor) {
        if (actor instanceof Label) return ((Label) actor).getStyle();
        if (actor instanceof TextButton) return ((TextButton) actor).getStyle();
        if (actor instanceof CheckBox) return ((CheckBox) actor).getStyle();
        if (actor instanceof TextField) return ((TextField) actor).getStyle();
        if (actor instanceof Slider) return ((Slider) actor).getStyle();
        if (actor instanceof ProgressBar) return ((ProgressBar) actor).getStyle();
        if (actor instanceof SelectBox) return ((SelectBox<?>) actor).getStyle();
        if (actor instanceof Window) return ((Window) actor).getStyle();
        return null;
    }

    public String toText() {
        if (entries.isEmpty()) return "Sin incidencias: todo el árbol es convertible.";
        StringBuilder out = new StringBuilder();
        for (Entry entry : entries) out.append(entry).append('\n');
        return out.toString();
    }
}
