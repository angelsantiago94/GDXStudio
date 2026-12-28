package com.gdxstudio.plugin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IdIndexAndRenamerTest {
    @TempDir Path dir;

    private Path write(Path relative, String content) throws Exception {
        Path file = dir.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        return file;
    }

    private void fixture() throws Exception {
        write(Path.of("assets/ui/menu.ui.json"), """
                {"skin": "skin.json", "root": {"type": "Table", "id": "root",
                 "children": [{"type": "TextButton", "id": "btnPlay", "props": {"text": "Jugar"}}]}}
                """);
        write(Path.of("core/src/main/java/com/example/Game.java"), """
                package com.example;
                public class Game {
                    void go() { screen.find("btnPlay"); screen.find("btnQuit"); }
                }
                """);
    }

    @Test
    void indexesIdsFromUiJsonFiles() throws Exception {
        fixture();
        IdIndex index = IdIndex.scan(dir);
        assertTrue(index.exists("btnPlay"));
        assertFalse(index.exists("btnQuit"));
        assertEquals("TextButton", index.lookup("btnPlay").type());
        assertEquals("menu.ui.json", index.lookup("btnPlay").file().getFileName().toString());
    }

    @Test
    void renamesIdInJsonAndJava() throws Exception {
        fixture();
        List<Path> changed = IdRenamer.rename(dir, "btnPlay", "btnStart");
        assertEquals(2, changed.size());
        assertTrue(Files.readString(dir.resolve("assets/ui/menu.ui.json")).contains("\"id\": \"btnStart\""));
        assertTrue(Files.readString(dir.resolve("core/src/main/java/com/example/Game.java")).contains("find(\"btnStart\")"));
    }

    @Test
    void rejectsInvalidRename() {
        assertThrows(IllegalArgumentException.class, () -> IdRenamer.rename(dir, "a", "a"));
        assertThrows(IllegalArgumentException.class, () -> IdRenamer.rename(dir, "", "b"));
    }
}
