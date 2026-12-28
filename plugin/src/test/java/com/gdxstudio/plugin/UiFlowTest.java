package com.gdxstudio.plugin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class UiFlowTest {
    @Test
    void scansGotoEdgesAndReportsBrokenLinks(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("menu.ui.json"), """
                { "version": 3, "root": { "type": "Table", "id": "root", "rows": [
                  [ { "type": "TextButton", "id": "btnPlay", "props": { "text": "Jugar", "goto": "game" } } ],
                  [ { "type": "TextButton", "id": "btnHelp", "props": { "text": "Ayuda", "goto": "help" } } ]
                ] } }
                """);
        Files.writeString(dir.resolve("game.ui.json"), """
                { "version": 3, "root": { "type": "Table", "id": "root", "rows": [
                  [ { "type": "TextButton", "id": "btnMenu", "props": { "text": "Menú", "goto": "menu" } } ]
                ] } }
                """);
        UiFlow.Flow flow = UiFlow.scan(dir);
        assertEquals(2, flow.screens().size());
        assertEquals(3, flow.edges().size());
        assertEquals(java.util.List.of("menu -> help"), flow.brokenLinks());
    }
}
