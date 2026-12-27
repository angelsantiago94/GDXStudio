package com.gdxstudio.plugin;

import com.badlogic.gdx.tools.texturepacker.TexturePacker;
import com.badlogic.gdx.utils.GdxNativesLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Empaqueta las imágenes de un directorio con TexturePacker (RF-30). */
public final class AtlasPacker {
    private static boolean nativesLoaded;

    /** Genera {@code <output>.atlas} y {@code <output>.png} desde {@code inputDir}. */
    public static void pack(Path inputDir, Path output) throws IOException {
        if (!Files.isDirectory(inputDir)) throw new IOException("Directorio de imágenes no encontrado: " + inputDir);
        if (!nativesLoaded) {
            GdxNativesLoader.load();
            nativesLoaded = true;
        }
        Files.createDirectories(output.getParent());
        String name = output.getFileName().toString();
        TexturePacker packer = new TexturePacker(inputDir.toFile(), new TexturePacker.Settings());
        try (java.util.stream.Stream<Path> files = Files.walk(inputDir)) {
            files.filter(Files::isRegularFile)
                    .filter(file -> isImage(file.getFileName().toString()))
                    .sorted()
                    .forEach(file -> packer.addImage(file.toFile()));
        }
        packer.pack(output.getParent().toFile(), name);
    }

    private static boolean isImage(String fileName) {
        String lower = fileName.toLowerCase();
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".tga") || lower.endsWith(".gif") || lower.endsWith(".bmp");
    }

    private AtlasPacker() {}
}
