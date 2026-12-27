package com.gdxstudio.plugin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProjectGeneratorTest {
    @TempDir Path dir;

    @Test
    void generatesCompleteProject() throws Exception {
        Path root = dir.resolve("MiJuego");
        ProjectGenerator.generate(root, "MiJuego", "com.example.mijuego");

        for (String file : new String[]{
                "settings.gradle", "build.gradle", "gradlew", "gradlew.bat",
                "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties",
                "core/build.gradle", "lwjgl3/build.gradle", "android/build.gradle",
                "gdxstudio/build.gradle",
                "core/src/main/java/com/example/mijuego/Main.java",
                "lwjgl3/src/main/java/com/example/mijuego/DesktopLauncher.java",
                "android/src/main/java/com/example/mijuego/AndroidLauncher.java",
                "android/AndroidManifest.xml",
                "assets/ui/menu.ui.json", "assets/fonts/DejaVuSans.ttf",
                "gdxstudio/src/main/java/com/gdxstudio/runtime/UiLoader.java"}) {
            assertTrue(Files.isRegularFile(root.resolve(file)), "falta " + file);
        }
        String main = Files.readString(root.resolve("core/src/main/java/com/example/mijuego/Main.java"));
        assertTrue(main.contains("package com.example.mijuego;"));
        assertTrue(main.contains("UiLoader.load"));
        assertFalse(main.contains("{{package}}"));
        String manifest = Files.readString(root.resolve("android/AndroidManifest.xml"));
        assertTrue(manifest.contains("android:label=\"MiJuego\""));
        String menu = Files.readString(root.resolve("assets/ui/menu.ui.json"));
        assertTrue(menu.contains("\"text\": \"MiJuego\""));
    }
}
