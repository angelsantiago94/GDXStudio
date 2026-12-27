package com.gdxstudio.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoundTripTest {
    static final String EXAMPLE = """
            {
              "version": 1,
              "viewport": { "type": "extend", "width": 1280, "height": 720 },
              "skin": "ui/uiskin.json",
              "root": {
                "type": "Table",
                "id": "root",
                "props": { "fillParent": true },
                "rows": [
                  [ { "type": "Label", "id": "title", "props": { "text": "Mi juego" },
                      "cell": { "padBottom": 32 } } ],
                  [ { "type": "TextButton", "id": "play", "props": { "text": "Jugar" },
                      "cell": { "width": 240, "height": 64 } } ]
                ]
              }
            }""";

    @Test
    void serializeParseIsIdempotent() {
        String first = UiSerializer.serialize(UiParser.parse(EXAMPLE));
        String second = UiSerializer.serialize(UiParser.parse(first));
        assertEquals(first, second);
    }

    @Test
    void keepsStructureAndOmitsDefaults() {
        String out = UiSerializer.serialize(UiParser.parse(EXAMPLE));
        assertTrue(out.contains("\"text\": \"Mi juego\""));
        assertTrue(out.contains("\"padBottom\": 32"));
        assertTrue(out.contains("\"width\": 240"));
        assertFalse(out.contains("visible"), "los valores por defecto no se guardan");
    }

    @Test
    void preservesUnknownFields() {
        String json = EXAMPLE.replace("\"skin\": \"ui/uiskin.json\"",
                "\"skin\": \"ui/uiskin.json\", \"autor\": \"yo\"");
        String out = UiSerializer.serialize(UiParser.parse(json));
        assertTrue(out.contains("\"autor\": \"yo\""));
        assertEquals(out, UiSerializer.serialize(UiParser.parse(out)));
    }

    @Test
    void sliderDefaultsAreOmitted() {
        UiDocument doc = UiParser.parse(
                "{ \"version\": 1, \"root\": { \"type\": \"Slider\", \"id\": \"s\", \"props\": { \"value\": 0, \"min\": 0, \"max\": 100, \"step\": 1 } } }");
        assertFalse(UiSerializer.serialize(doc).contains("\"props\""));
    }
}
