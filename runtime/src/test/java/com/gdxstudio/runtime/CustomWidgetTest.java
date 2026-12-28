package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomWidgetTest {
    @Test
    void registeredWidgetParsesAndLooksUp() {
        WidgetRegistry.register(new WidgetDef("MiWidget", ChildRule.LEAF,
                (node, h) -> new Label("mi widget", h.skin()))
                .prop("text", String.class, "", (a, v) -> ((Label) a).setText((String) v)));
        assertNotNull(WidgetRegistry.lookup("MiWidget"));
        UiDocument doc = UiParser.parse(
                "{ \"version\": 3, \"root\": { \"type\": \"MiWidget\", \"id\": \"w\", \"props\": { \"text\": \"Hola\" } } }");
        assertEquals("Hola", doc.root.props.get("text"));
    }

    @Test
    void declaredCustomWidgetParsesAsPlaceholder() {
        CustomWidgets.allow("MarcadorPropio");
        UiDocument doc = UiParser.parse(
                "{ \"version\": 3, \"root\": { \"type\": \"MarcadorPropio\", \"id\": \"w\" } }");
        assertEquals("MarcadorPropio", doc.root.type);
        assertNull(WidgetRegistry.lookup("MarcadorPropio"));
    }

    @Test
    void unregisteredWidgetStillRejected() {
        assertThrows(UiException.class, () -> UiParser.parse(
                "{ \"version\": 3, \"root\": { \"type\": \"NoRegistrado\", \"id\": \"x\" } }"));
    }
}
