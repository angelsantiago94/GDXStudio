package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.SplitPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextArea;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.utils.Array;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Captura de una pantalla en ejecución (1.3 F1): recorre el árbol de
 * actores de un {@link Stage} y genera un {@link UiDocument} v3, la
 * operación inversa de {@link UiLoader}. Solo se capturan las propiedades
 * legibles de cada widget; lo demás queda en {@link CaptureResult#warnings}.
 */
public final class StageCapture {
    public static final class CaptureResult {
        public final UiDocument document;
        public final List<String> warnings;

        CaptureResult(UiDocument document, List<String> warnings) {
            this.document = document;
            this.warnings = warnings;
        }
    }

    private final List<String> warnings = new ArrayList<>();
    private final Map<String, Integer> idCounts = new LinkedHashMap<>();

    /** Captura el primer actor raíz del stage como raíz del documento. */
    public CaptureResult capture(Stage stage) {
        UiDocument doc = new UiDocument();
        if (stage.getActors().size == 0) {
            warnings.add("El stage no tiene actores.");
            return new CaptureResult(doc, warnings);
        }
        if (stage.getActors().size > 1)
            warnings.add("El stage tiene " + stage.getActors().size
                    + " actores raíz; solo se captura el primero.");
        doc.root = captureActor(stage.getActors().get(0));
        return new CaptureResult(doc, warnings);
    }

    /** Captura un actor raíz directamente (sin Stage; usado en tests). */
    CaptureResult captureRoot(Actor root) {
        UiDocument doc = new UiDocument();
        doc.root = captureActor(root);
        return new CaptureResult(doc, warnings);
    }

    private UiNode captureActor(Actor actor) {
        UiNode node = new UiNode();
        node.type = typeOf(actor);
        node.id = uniqueId(node.type, actor.getName(), textOf(actor));
        if (!actor.isVisible()) node.props.put("visible", false);
        captureProps(actor, node);
        // TextButton y CheckBox extienden Table: se tratan como hojas antes.
        if (actor instanceof Table && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Button))
            captureTable((Table) actor, node);
        else if (isContainer(actor)) captureChildren((Group) actor, node);
        return node;
    }

    /** Contenedores con hijos editables; los widgets hoja no se recursan
     *  (sus hijos internos, p. ej. el Image del CheckBox, no son UI). */
    private static boolean isContainer(Actor actor) {
        return actor instanceof Stack || actor instanceof ScrollPane
                || actor instanceof SplitPane || actor instanceof Window
                || actor.getClass().getName().startsWith("com.badlogic.gdx.scenes.scene2d.ui.Container");
    }

    private static String typeOf(Actor actor) {
        // CheckBox extiende TextButton y ambos extienden Table: primero hojas.
        if (actor instanceof CheckBox) return "CheckBox";
        if (actor instanceof TextButton) return "TextButton";
        if (actor instanceof Table) return "Table";
        if (actor instanceof Stack) return "Stack";
        if (actor instanceof ScrollPane) return "ScrollPane";
        if (actor instanceof SplitPane) return "SplitPane";
        if (actor instanceof Window) return "Window";
        if (actor instanceof Label) return "Label";
        if (actor instanceof TextField) return "TextField";
        if (actor instanceof TextArea) return "TextArea";
        if (actor instanceof Slider) return "Slider";
        if (actor instanceof ProgressBar) return "ProgressBar";
        if (actor instanceof SelectBox) return "SelectBox";
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.List) return "List";
        // Actor sin equivalente en WidgetRegistry: se conserva como tipo propio.
        String name = actor.getClass().getSimpleName();
        if (name.isEmpty()) name = actor.getClass().getSuperclass().getSimpleName();
        return name;
    }

    private String uniqueId(String type, String name, String text) {
        String base = name != null && !name.isEmpty() ? name : IdAssigner.baseId(type, text);
        int count = idCounts.getOrDefault(base, 0) + 1;
        idCounts.put(base, count);
        return count == 1 ? base : base + "_" + count;
    }

    /** Texto legible del actor para derivar ids (solo widgets con texto). */
    private static String textOf(Actor actor) {
        if (actor instanceof Label) return ((Label) actor).getText().toString();
        if (actor instanceof TextButton) return ((TextButton) actor).getText().toString();
        if (actor instanceof CheckBox) return ((CheckBox) actor).getText().toString();
        if (actor instanceof TextField) return ((TextField) actor).getText();
        if (actor instanceof Window) return ((Window) actor).getTitleLabel().getText().toString();
        return null;
    }

    private void captureProps(Actor actor, UiNode node) {
        if (actor instanceof CheckBox) {
            node.props.put("text", ((CheckBox) actor).getText().toString());
            node.props.put("checked", ((CheckBox) actor).isChecked());
        } else if (actor instanceof Label) node.props.put("text", ((Label) actor).getText().toString());
        else if (actor instanceof TextButton) node.props.put("text", ((TextButton) actor).getText().toString()); else if (actor instanceof TextField) node.props.put("text", ((TextField) actor).getText());
        else if (actor instanceof TextArea) node.props.put("text", ((TextArea) actor).getText());
        else if (actor instanceof Slider) {
            Slider slider = (Slider) actor;
            node.props.put("min", num(slider.getMinValue()));
            node.props.put("max", num(slider.getMaxValue()));
            node.props.put("step", num(slider.getStepSize()));
            node.props.put("value", num(slider.getValue()));
        } else if (actor instanceof ProgressBar) {
            ProgressBar bar = (ProgressBar) actor;
            node.props.put("min", num(bar.getMinValue()));
            node.props.put("max", num(bar.getMaxValue()));
            node.props.put("value", num(bar.getValue()));
        } else if (actor instanceof SelectBox) {
            SelectBox<?> box = (SelectBox<?>) actor;
            node.props.put("items", strings(box.getItems()));
            node.props.put("selectedIndex", box.getSelectedIndex());
        } else if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.List) {
            node.props.put("items", strings(((com.badlogic.gdx.scenes.scene2d.ui.List<?>) actor).getItems()));
        } else if (actor instanceof Window) {
            node.props.put("title", ((Window) actor).getTitleLabel().getText().toString());
        } else if (actor instanceof SplitPane) {
            node.props.put("vertical", ((SplitPane) actor).isVertical());
        } else if (actor instanceof Table) {
            // fillParent no es legible en 1.14.2: queda el valor por defecto.
        } else {
            warnings.add("Tipo no registrado en WidgetRegistry: " + node.type
                    + " (id '" + node.id + "') — se captura como tipo propio.");
        }
    }

    private void captureTable(Table table, UiNode node) {
        Map<Integer, List<UiNode>> byRow = new LinkedHashMap<>();
        for (Cell<?> cell : table.getCells()) {
            Actor child = cell.getActor();
            if (child == null) continue;
            UiNode childNode = captureActor(child);
            childNode.cell = captureCell(cell);
            byRow.computeIfAbsent(cell.getRow(), k -> new ArrayList<>()).add(childNode);
        }
        node.rows = new ArrayList<>(byRow.values());
    }

    private static LinkedHashMap<String, Object> captureCell(Cell<?> cell) {
        LinkedHashMap<String, Object> props = new LinkedHashMap<>();
        if (cell.getPadTop() != 0) props.put("padTop", num(cell.getPadTop()));
        if (cell.getPadBottom() != 0) props.put("padBottom", num(cell.getPadBottom()));
        if (cell.getPadLeft() != 0) props.put("padLeft", num(cell.getPadLeft()));
        if (cell.getPadRight() != 0) props.put("padRight", num(cell.getPadRight()));
        // Los valores por defecto de Cell en 1.14.2 son fillX/fillY = 1f y
        // align = 1 (centro): no se capturan para no ensuciar el documento.
        if (cell.getFillX() != null && cell.getFillX() != 1f) props.put("fillX", true);
        if (cell.getFillY() != null && cell.getFillY() != 1f) props.put("fillY", true);
        if (cell.getExpandX() != null && cell.getExpandX() > 0) props.put("expandX", true);
        if (cell.getExpandY() != null && cell.getExpandY() > 0) props.put("expandY", true);
        if (cell.getAlign() != null && cell.getAlign() != 1) props.put("align", cell.getAlign());
        if (cell.getColspan() != null && cell.getColspan() > 1) props.put("colspan", cell.getColspan());
        return props.isEmpty() ? null : props;
    }

    private void captureChildren(Group group, UiNode node) {
        node.children = new ArrayList<>();
        for (Actor child : group.getChildren()) node.children.add(captureActor(child));
    }

    private static Object num(float value) {
        return value == (int) value ? (Object) (int) value : (Object) value;
    }

    private static String[] strings(Array<?> items) {
        String[] result = new String[items.size];
        for (int i = 0; i < items.size; i++) result[i] = String.valueOf(items.get(i));
        return result;
    }
}
