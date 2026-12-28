package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ScreenTemplatesTest {
    @Test
    void everyTemplateParses(@TempDir Path dir) throws Exception {
        for (String name : ScreenTemplates.names()) {
            Path created = ScreenTemplates.create(dir, name, "pantalla_" + name.replace(' ', '_'));
            assertTrue(Files.isRegularFile(created));
            assertDoesNotThrow(() -> UiParser.parse(Files.readString(created)));
        }
    }

    @Test
    void rejectsExistingTarget(@TempDir Path dir) throws Exception {
        ScreenTemplates.create(dir, "Pausa", "pausa");
        assertThrows(Exception.class, () -> ScreenTemplates.create(dir, "Pausa", "pausa"));
    }

    @Test
    void captureFileNames() {
        assertEquals("menu_1280x720.png",
                BatchCaptures.fileName("menu", new BatchCaptures.Resolution(1280, 720), null));
        assertEquals("menu_720x1280_en.png",
                BatchCaptures.fileName("menu", new BatchCaptures.Resolution(720, 1280), "en"));
    }
}
