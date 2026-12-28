package com.gdxstudio.plugin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TemplateLibraryTest {
    @TempDir Path dir;

    @Test
    void createsScreenTemplate() throws Exception {
        Path file = TemplateLibrary.create(dir, TemplateLibrary.Kind.SCREEN,
                "com.example.mijuego", "MenuScreen");
        assertTrue(Files.isRegularFile(file));
        String content = Files.readString(file);
        assertTrue(content.contains("package com.example.mijuego;"));
        assertTrue(content.contains("public class MenuScreen implements Screen"));
        assertFalse(content.contains("{{"));
    }

    @Test
    void createsApplicationListenerTemplate() throws Exception {
        Path file = TemplateLibrary.create(dir, TemplateLibrary.Kind.APPLICATION_LISTENER,
                "com.example.mijuego", "Main");
        assertTrue(Files.readString(file).contains("implements ApplicationListener"));
    }

    @Test
    void createsActorTemplate() throws Exception {
        Path file = TemplateLibrary.create(dir, TemplateLibrary.Kind.ACTOR,
                "com.example.mijuego", "HealthBar");
        assertTrue(Files.readString(file).contains("extends Actor"));
    }
}
