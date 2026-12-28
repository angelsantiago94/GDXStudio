package com.gdxstudio.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FormatV2Test {
    private static final String V1 = """
            { "version": 1, "viewport": { "type": "extend", "width": 1280, "height": 720 },
              "root": { "type": "Table", "id": "root",
                        "rows": [[{ "type": "Label", "id": "title", "props": { "text": "Hola" } }]] } }
            """;

    private static final String V2 = """
            { "version": 2, "viewport": { "type": "extend", "width": 1280, "height": 720 },
              "components": [
                { "name": "ScoreBox", "root": { "type": "Table", "id": "box",
                    "rows": [[{ "type": "Label", "id": "score", "props": { "text": "0" } }]] } }
              ],
              "i18n": { "bundle": "strings", "defaultLocale": "es",
                        "locales": { "es": { "play": "Jugar" }, "en": { "play": "Play" } } },
              "root": { "type": "Table", "id": "root", "rows": [
                [ { "component": "ScoreBox", "id": "hud1", "props": { "width": 200.0 } },
                  { "component": "ScoreBox", "id": "hud2" } ],
                [ { "type": "TextButton", "id": "btnPlay", "props": { "text": "@play" },
                    "orientation": { "portrait": { "width": 300.0 }, "landscape": { "width": 200.0 } } } ]
              ] } }
            """;

    @Test
    void migratesV1ToV2() {
        UiDocument doc = UiParser.parse(V1);
        assertEquals(3, doc.version);
        assertTrue(doc.components.isEmpty());
        assertNull(doc.i18n);
        assertTrue(UiSerializer.serialize(doc).contains("\"version\": 3"));
        // La pantalla v1 sigue abriéndose tras la migración.
        assertDoesNotThrow(() -> UiParser.parse(UiSerializer.serialize(doc)));
    }

    @Test
    void rejectsFutureVersion() {
        assertThrows(UiException.class, () -> UiParser.parse(V1.replace("\"version\": 1", "\"version\": 4")));
    }

    @Test
    void expandsComponentInstancesWithNamespacedIds() {
        UiDocument expanded = ComponentExpander.expand(UiParser.parse(V2));
        UiNode first = expanded.root.rows.get(0).get(0);
        UiNode second = expanded.root.rows.get(0).get(1);
        assertEquals("Table", first.type);
        assertEquals("hud1", first.id);
        assertEquals("hud1.score", first.rows.get(0).get(0).id);
        assertEquals("hud2.score", second.rows.get(0).get(0).id);
        assertEquals(200.0, first.props.get("width"));
    }

    @Test
    void detectsCircularComponentReferences() {
        String circular = """
                { "version": 2, "root": { "type": "Table", "id": "root", "rows": [[{ "component": "A", "id": "a" }]] },
                  "components": [
                    { "name": "A", "root": { "type": "Table", "id": "aRoot", "rows": [[{ "component": "B", "id": "b" }]] } },
                    { "name": "B", "root": { "type": "Table", "id": "bRoot", "rows": [[{ "component": "A", "id": "a2" }]] } }
                  ] }
                """;
        assertThrows(UiException.class, () -> ComponentExpander.expand(UiParser.parse(circular)));
    }

    @Test
    void rejectsUnknownComponent() {
        String unknown = V2.replace("\"component\": \"ScoreBox\"", "\"component\": \"Nope\"");
        assertThrows(UiException.class, () -> ComponentExpander.expand(UiParser.parse(unknown)));
    }

    @Test
    void roundTripsComponentsI18nAndOrientation() {
        UiDocument doc = UiParser.parse(V2);
        UiDocument reparsed = UiParser.parse(UiSerializer.serialize(doc));
        assertEquals(1, reparsed.components.size());
        assertEquals("ScoreBox", reparsed.components.get(0).name);
        assertEquals("Jugar", reparsed.i18n.resolve("play", "es"));
        assertEquals("Play", reparsed.i18n.resolve("play", "en"));
        assertEquals("Jugar", reparsed.i18n.resolve("play", "fr")); // fallback al por defecto
        assertTrue(reparsed.i18n.isMissing("missing", "en"));
        UiNode button = reparsed.root.rows.get(1).get(0);
        assertEquals(300.0, button.orientation.get("portrait").get("width"));
    }

    @Test
    void appliesOrientationOverrides() {
        UiDocument doc = UiParser.parse(V2);
        OrientationResolver.apply(doc.root, "portrait");
        assertEquals(300.0, doc.root.rows.get(1).get(0).props.get("width"));
        assertEquals("portrait", OrientationResolver.of(720, 1280));
        assertEquals("landscape", OrientationResolver.of(1280, 720));
    }

    @Test
    void appliesTestDataOnlyToPreviewWidgets() {
        UiDocument doc = UiParser.parse(V2);
        TestData.apply(doc.root);
        assertEquals(TestData.LONG_TEXT, doc.root.rows.get(1).get(0).props.get("text"));
    }
}
