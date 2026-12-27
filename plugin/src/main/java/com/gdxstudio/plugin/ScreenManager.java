package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiNode;
import com.gdxstudio.runtime.UiParser;
import com.gdxstudio.runtime.UiSerializer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Creación, duplicado, renombrado y borrado de pantallas .ui.json. */
public final class ScreenManager {
    public static final String SUFFIX = ".ui.json";

    /** Crea una pantalla nueva con una Table raíz vacía. Devuelve la ruta. */
    public static Path create(Path dir, String name) throws IOException {
        Files.createDirectories(dir);
        Path file = dir.resolve(name + SUFFIX);
        if (Files.exists(file)) throw new IOException("Ya existe: " + file.getFileName());
        UiDocument doc = new UiDocument();
        doc.root = new UiNode();
        doc.root.type = "Table";
        doc.root.id = "root";
        doc.root.props.put("fillParent", true);
        doc.root.rows = java.util.Collections.emptyList();
        writeAtomic(file, UiSerializer.serialize(doc));
        return file;
    }

    public static Path duplicate(Path source, String newName) throws IOException {
        UiDocument doc = UiParser.parse(Files.readString(source));
        Path target = source.getParent().resolve(newName + SUFFIX);
        if (Files.exists(target)) throw new IOException("Ya existe: " + target.getFileName());
        writeAtomic(target, UiSerializer.serialize(doc));
        return target;
    }

    public static Path rename(Path source, String newName) throws IOException {
        Path target = source.getParent().resolve(newName + SUFFIX);
        if (Files.exists(target)) throw new IOException("Ya existe: " + target.getFileName());
        Files.move(source, target);
        return target;
    }

    public static void delete(Path file) throws IOException {
        Files.delete(file);
    }

    /** Escaneo: pantallas .ui.json de un directorio, ordenadas por nombre. */
    public static java.util.List<Path> listScreens(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return java.util.Collections.emptyList();
        try (var stream = Files.list(dir)) {
            return stream.filter(p -> p.getFileName().toString().endsWith(SUFFIX))
                    .sorted().toList();
        }
    }

    static void writeAtomic(Path file, String content) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, content);
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private ScreenManager() {}
}
