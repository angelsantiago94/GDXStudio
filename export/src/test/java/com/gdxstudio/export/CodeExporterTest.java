package com.gdxstudio.export;

import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CodeExporterTest {
    private static final String DOC = """
            {"version": 1, "viewport": {"type": "fit", "width": 1280, "height": 720},
             "root": {"type": "Table", "id": "root", "rows": [
               [{"type": "Label", "id": "title", "props": {"text": "Mi juego"}}],
               [{"type": "TextButton", "id": "play", "props": {"text": "Jugar"}}]]}}
            """;

    @Test
    void generatesOneFieldPerId() {
        UiDocument doc = UiParser.parse(DOC);
        String code = CodeExporter.export(doc, "com.example.game", "MenuUi");
        assertTrue(code.startsWith("// Generado por GdxStudio"));
        assertTrue(code.contains("package com.example.game;"));
        assertTrue(code.contains("public Table root;"));
        assertTrue(code.contains("public Label title;"));
        assertTrue(code.contains("public TextButton play;"));
        assertTrue(code.contains("play = screen.find(\"play\", TextButton.class);"));
    }

    @Test
    void exportToFileRefusesToOverwrite(@TempDir Path dir) throws Exception {
        UiDocument doc = UiParser.parse(DOC);
        Path target = dir.resolve("MenuUi.java");
        CodeExporter.exportToFile(doc, "com.example.game", target);
        assertTrue(Files.isRegularFile(target));
        assertThrows(Exception.class, () -> CodeExporter.exportToFile(doc, "com.example.game", target));
    }
}
