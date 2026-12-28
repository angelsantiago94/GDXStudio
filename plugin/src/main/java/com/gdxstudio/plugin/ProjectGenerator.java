package com.gdxstudio.plugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;

/** Genera un proyecto Gradle (core, gdxstudio, lwjgl3, android) desde las
 *  plantillas empaquetadas en los recursos del plugin (referencia gdx-liftoff). */
public final class ProjectGenerator {
    private static final List<String> FILES = List.of(
            "settings.gradle", "build.gradle", "gradle.properties",
            "gdxstudio/build.gradle", "core/build.gradle", "lwjgl3/build.gradle",
            "android/build.gradle", "android/AndroidManifest.xml",
            "assets/ui/menu.ui.json");

    /** Genera el proyecto en {@code root} (debe no existir o estar vacío). */
    public static void generate(Path root, String name, String packageName) throws IOException {
        if (Files.exists(root) && !Files.isDirectory(root)) throw new IOException("No es un directorio: " + root);
        Files.createDirectories(root);
        String packagePath = packageName.replace('.', '/');
        Map<String, String> values = Map.of(
                "{{name}}", name, "{{package}}", packageName, "{{packagePath}}", packagePath);
        for (String file : FILES) write(root.resolve(file), readResource("project-template/" + file), values);

        writeJava(root.resolve("core/src/main/java").resolve(packagePath).resolve("Main.java"),
                readResource("project-template/core/src/main/java/Main.java"), values);
        writeJava(root.resolve("lwjgl3/src/main/java").resolve(packagePath).resolve("DesktopLauncher.java"),
                readResource("project-template/lwjgl3/src/main/java/DesktopLauncher.java"), values);
        writeJava(root.resolve("android/src/main/java").resolve(packagePath).resolve("AndroidLauncher.java"),
                readResource("project-template/android/src/main/java/AndroidLauncher.java"), values);

        write(root.resolve(".gitignore"), readResource("project-template/gitignore"), values);
        copyWrapper(root);
        copyRuntimeSources(root);
        copyFont(root);
    }

    private static void writeJava(Path target, String content, Map<String, String> values) throws IOException {
        Files.createDirectories(target.getParent());
        write(target, content, values);
    }

    private static void write(Path target, String content, Map<String, String> values) throws IOException {
        Files.createDirectories(target.getParent());
        String result = content;
        for (Map.Entry<String, String> entry : values.entrySet())
            result = result.replace(entry.getKey(), entry.getValue());
        Files.writeString(target, result, StandardCharsets.UTF_8);
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = ProjectGenerator.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) throw new IOException("Plantilla no encontrada: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void copyWrapper(Path root) throws IOException {
        copyResource("project-template/gradlew", root.resolve("gradlew"), true);
        copyResource("project-template/gradlew.bat", root.resolve("gradlew.bat"), false);
        copyResource("project-template/gradle/wrapper/gradle-wrapper.jar",
                root.resolve("gradle/wrapper/gradle-wrapper.jar"), false);
        copyResource("project-template/gradle/wrapper/gradle-wrapper.properties",
                root.resolve("gradle/wrapper/gradle-wrapper.properties"), false);
    }

    private static void copyRuntimeSources(Path root) throws IOException {
        Path target = root.resolve("gdxstudio/src/main/java");
        Files.createDirectories(target);
        for (String file : List.of("ChildRule.java", "PropDef.java", "WidgetDef.java", "WidgetRegistry.java",
                "UiDocument.java", "UiException.java", "UiNode.java", "UiParser.java", "UiSerializer.java",
                "UiLoader.java", "UiScreen.java", "RuntimeInfo.java")) {
            copyResource("project-template/gdxstudio/src/main/java/com/gdxstudio/runtime/" + file,
                    target.resolve("com/gdxstudio/runtime").resolve(file), false);
        }
    }

    private static void copyFont(Path root) throws IOException {
        for (String candidate : List.of("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                "/usr/share/fonts/TTF/DejaVuSans.ttf")) {
            Path font = Path.of(candidate);
            if (Files.isRegularFile(font)) {
                Path target = root.resolve("assets/fonts/DejaVuSans.ttf");
                Files.createDirectories(target.getParent());
                Files.copy(font, target, StandardCopyOption.REPLACE_EXISTING);
                return;
            }
        }
        throw new IOException("No se encontró DejaVuSans.ttf del sistema para assets/fonts");
    }

    private static void copyResource(String resource, Path target, boolean executable) throws IOException {
        try (InputStream in = ProjectGenerator.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) throw new IOException("Recurso no encontrado: " + resource);
            Files.createDirectories(target.getParent());
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            if (executable) target.toFile().setExecutable(true, false);
        }
    }

    private ProjectGenerator() {}
}
