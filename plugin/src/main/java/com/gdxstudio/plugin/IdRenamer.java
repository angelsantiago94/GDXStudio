package com.gdxstudio.plugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Renombra un {@code id} en todos los .ui.json y en las llamadas
 *  {@code find("id")} del código Java del proyecto (RF-24). */
public final class IdRenamer {
    /** Renombra {@code oldId} a {@code newId} bajo {@code root}. Devuelve
     *  la lista de ficheros modificados. */
    public static List<Path> rename(Path root, String oldId, String newId) throws IOException {
        if (oldId == null || oldId.isBlank() || newId == null || newId.isBlank()
                || oldId.equals(newId))
            throw new IllegalArgumentException("Ids inválidos: '" + oldId + "' -> '" + newId + "'");
        List<Path> changed = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(Files::isRegularFile)
                    .filter(file -> {
                        String name = file.getFileName().toString();
                        return name.endsWith(".ui.json") || name.endsWith(".java");
                    })
                    .sorted()
                    .forEach(file -> {
                        try {
                            String content = Files.readString(file);
                            String updated = renameIn(content, oldId, newId, file.getFileName().toString().endsWith(".java"));
                            if (!updated.equals(content)) {
                                Files.writeString(file, updated);
                                changed.add(file);
                            }
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        return changed;
    }

    private static String renameIn(String content, String oldId, String newId, boolean isJava) {
        if (isJava) {
            return Pattern.compile("find\\(\\s*\"" + Pattern.quote(oldId) + "\"\\s*\\)")
                    .matcher(content)
                    .replaceAll(java.util.regex.Matcher.quoteReplacement("find(\"" + newId + "\")"));
        }
        return content.replace("\"id\": \"" + oldId + "\"", "\"id\": \"" + newId + "\"");
    }

    private IdRenamer() {}
}
