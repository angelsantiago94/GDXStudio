package com.gdxstudio.plugin;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

/** Índice de los {@code id} de pantalla de todos los .ui.json del proyecto (RF-23). */
public final class IdIndex {
    /** id -> (archivo, tipo de nodo). */
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public record Entry(Path file, String type) {}

    /** Escanea recursivamente {@code root} buscando ficheros .ui.json. */
    public static IdIndex scan(Path root) throws IOException {
        IdIndex index = new IdIndex();
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().endsWith(".ui.json"))
                    .sorted()
                    .forEach(file -> index.indexFile(file));
        }
        return index;
    }

    private void indexFile(Path file) {
        try {
            JsonValue root = new JsonReader().parse(Files.readString(file));
            collect(root, file);
        } catch (Exception ignored) {
            // Ficheros ilegibles no entran en el índice.
        }
    }

    private void collect(JsonValue node, Path file) {
        if (node.isObject()) {
            String id = node.getString("id", null);
            if (id != null && !id.isBlank())
                entries.putIfAbsent(id, new Entry(file, node.getString("type", "?")));
            for (JsonValue child = node.child; child != null; child = child.next)
                collect(child, file);
        } else if (node.isArray()) {
            for (JsonValue child = node.child; child != null; child = child.next)
                collect(child, file);
        }
    }

    public Entry lookup(String id) {
        return entries.get(id);
    }

    public boolean exists(String id) {
        return entries.containsKey(id);
    }

    public Map<String, Entry> entries() {
        return Map.copyOf(entries);
    }
}
