package com.gdxstudio.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ParserErrorsTest {
    @Test
    void duplicateIds() {
        assertThrows(UiException.class, () -> UiParser.parse(
                "{ \"version\": 1, \"root\": { \"type\": \"Table\", \"id\": \"r\", \"rows\": "
                        + "[[{ \"type\": \"Label\", \"id\": \"a\" }], [{ \"type\": \"Label\", \"id\": \"a\" }]] } }"));
    }

    @Test
    void unknownType() {
        assertThrows(UiException.class, () -> UiParser.parse(
                "{ \"version\": 1, \"root\": { \"type\": \"WidgetInventado\", \"id\": \"x\" } }"));
    }

    @Test
    void leafWithChildren() {
        assertThrows(UiException.class, () -> UiParser.parse(
                "{ \"version\": 1, \"root\": { \"type\": \"Label\", \"id\": \"l\", "
                        + "\"children\": [{ \"type\": \"Label\", \"id\": \"c\" }] } }"));
    }

    @Test
    void containerNeedsExactlyOneChild() {
        assertThrows(UiException.class, () -> UiParser.parse(
                "{ \"version\": 1, \"root\": { \"type\": \"Container\", \"id\": \"c\", \"children\": [] } }"));
    }

    @Test
    void unsupportedVersion() {
        assertThrows(UiException.class, () -> UiParser.parse(
                "{ \"version\": 3, \"root\": { \"type\": \"Label\", \"id\": \"l\" } }"));
    }

    @Test
    void missingRoot() {
        assertThrows(UiException.class, () -> UiParser.parse("{ \"version\": 1 }"));
    }

    @Test
    void damagedJson() {
        assertThrows(UiException.class, () -> UiParser.parse("{ no es json"));
    }
}
