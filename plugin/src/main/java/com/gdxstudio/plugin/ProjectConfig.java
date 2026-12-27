package com.gdxstudio.plugin;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuración del proyecto en {@code gdxstudio.json} (raíz del proyecto).
 * Solo guarda la carpeta de assets; el resto de ajustes llega en fases
 * posteriores.
 */
public final class ProjectConfig {
    private static final String FILE_NAME = "gdxstudio.json";
    private static final String[] CANDIDATES = {"android/assets", "core/assets", "lwjgl3/assets", "assets"};

    public String assetsDir;
    public String gamePackage;

    public static ProjectConfig load(Path projectRoot) {
        Path file = projectRoot.resolve(FILE_NAME);
        if (!Files.isRegularFile(file)) return null;
        try {
            JsonValue root = new JsonReader().parse(Files.readString(file));
            ProjectConfig config = new ProjectConfig();
            config.assetsDir = root.getString("assetsDir", null);
            config.gamePackage = root.getString("gamePackage", null);
            return config;
        } catch (Exception e) {
            return null;
        }
    }

    public void save(Path projectRoot) throws IOException {
        String json = "{\n  \"assetsDir\": \"" + (assetsDir == null ? "" : assetsDir) + "\"\n}\n";
        Files.writeString(projectRoot.resolve(FILE_NAME), json);
    }

    /** Primera carpeta de assets conocida que exista bajo la raíz. */
    public static Path detectAssetsDir(Path projectRoot) {
        for (String candidate : CANDIDATES) {
            Path dir = projectRoot.resolve(candidate);
            if (Files.isDirectory(dir)) return dir;
        }
        return null;
    }

    /** Busca gdxstudio.json subiendo desde {@code from} hasta {@code maxDepth} niveles. */
    public static Path findProjectRoot(Path from, int maxDepth) {
        Path dir = from;
        for (int i = 0; i <= maxDepth && dir != null; i++) {
            if (Files.isRegularFile(dir.resolve(FILE_NAME))) return dir;
            dir = dir.getParent();
        }
        return null;
    }

    public ProjectConfig() {}
}
