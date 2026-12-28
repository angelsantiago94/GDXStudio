package com.gdxstudio.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ImportComparisonTest {
    private static UiDocument doc(String text) {
        return UiParser.parse("{ \"version\": 3, \"root\": { \"type\": \"Table\", \"id\": \"tbl\", "
                + "\"rows\": [[{ \"type\": \"TextButton\", \"id\": \"btn_jugar\", "
                + "\"props\": { \"text\": \"" + text + "\" } }]] } }");
    }

    @Test
    void identicalDocumentsCompareEqual() {
        assertTrue(ImportComparison.compare(doc("Jugar"), doc("Jugar")).identical());
    }

    @Test
    void differentTextIsReported() {
        ImportComparison comparison = ImportComparison.compare(doc("Jugar"), doc("Salir"));
        assertFalse(comparison.identical());
        assertTrue(comparison.differences.stream().anyMatch(d -> d.contains("text")),
                comparison.differences.toString());
    }

    @Test
    void idsAreDerivedFromTypeAndText() {
        assertEquals("btn_jugar", IdAssigner.baseId("TextButton", "Jugar"));
        assertEquals("chk_musica", IdAssigner.baseId("CheckBox", "Música"));
        assertEquals("lbl_hola_mundo", IdAssigner.baseId("Label", "Hola mundo!"));
        assertEquals("tbl", IdAssigner.baseId("Table", null));
        assertEquals("sel", IdAssigner.baseId("SelectBox", ""));
    }
}
