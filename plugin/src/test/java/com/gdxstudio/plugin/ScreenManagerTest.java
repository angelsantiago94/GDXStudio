package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ScreenManagerTest {
    @TempDir Path dir;

    @Test
    void createMakesParsableTableScreen() throws Exception {
        Path file = ScreenManager.create(dir, "menu");
        assertTrue(Files.isRegularFile(file));
        assertEquals("Table", UiParser.parse(Files.readString(file)).root.type);
    }

    @Test
    void duplicateCopiesContent() throws Exception {
        Path original = ScreenManager.create(dir, "menu");
        Path copy = ScreenManager.duplicate(original, "menu2");
        assertEquals(Files.readString(original), Files.readString(copy));
    }

    @Test
    void renameMovesFile() throws Exception {
        Path original = ScreenManager.create(dir, "menu");
        Path renamed = ScreenManager.rename(original, "main");
        assertFalse(Files.exists(original));
        assertTrue(Files.isRegularFile(renamed));
    }

    @Test
    void deleteRemovesFile() throws Exception {
        Path file = ScreenManager.create(dir, "menu");
        ScreenManager.delete(file);
        assertFalse(Files.exists(file));
    }

    @Test
    void listScreensOnlyUiJson() throws Exception {
        ScreenManager.create(dir, "a");
        ScreenManager.create(dir, "b");
        Files.writeString(dir.resolve("notas.txt"), "x");
        assertEquals(2, ScreenManager.listScreens(dir).size());
    }
}
