package com.gdxstudio.runtime;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UiReviewTest {
    @Test
    void warnsAboutSmallButtonsLongTextsAndOffscreenWidgets() {
        UiDocument doc = UiParser.parse("""
                { "version": 2, "viewport": { "type": "extend", "width": 1280, "height": 720 },
                  "root": { "type": "Table", "id": "root", "rows": [
                    [ { "type": "TextButton", "id": "tiny", "props": { "text": "OK" }, "cell": { "width": 30, "height": 30 } } ],
                    [ { "type": "Label", "id": "long", "props": { "text": "Este texto es demasiado largo para caber" } } ],
                    [ { "type": "Label", "id": "lost", "props": { "text": "x", "x": 2000 } } ],
                    [ { "type": "TextButton", "id": "fine", "props": { "text": "Jugar" }, "cell": { "width": 200, "height": 50 } } ]
                  ] } }
                """);
        List<String> warnings = UiReview.review(doc);
        assertEquals(3, warnings.size());
        assertTrue(warnings.get(0).contains("tiny"));
        assertTrue(warnings.get(1).contains("long"));
        assertTrue(warnings.get(2).contains("lost"));
    }

    @Test
    void cleanScreenHasNoWarnings() {
        UiDocument doc = UiParser.parse("""
                { "version": 2, "root": { "type": "Table", "id": "root", "rows": [
                  [ { "type": "TextButton", "id": "ok", "props": { "text": "Jugar" }, "cell": { "width": 200, "height": 50 } } ]
                ] } }
                """);
        assertTrue(UiReview.review(doc).isEmpty());
    }
}
