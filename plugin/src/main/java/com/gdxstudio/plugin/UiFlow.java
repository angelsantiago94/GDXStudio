package com.gdxstudio.plugin;

import com.gdxstudio.runtime.UiDocument;
import com.gdxstudio.runtime.UiNode;
import com.gdxstudio.runtime.UiParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Mapa de navegación entre pantallas (E2): las transiciones se declaran con
 * la prop {@code goto} en los botones. El juego las interpreta; el editor
 * solo las visualiza.
 */
public final class UiFlow {
    public record Edge(String from, String to, String nodeId) {}

    public record Flow(List<String> screens, List<Edge> edges) {
        public List<String> brokenLinks() {
            List<String> broken = new ArrayList<>();
            for (Edge edge : edges)
                if (!screens.contains(edge.to())) broken.add(edge.from() + " -> " + edge.to());
            return broken;
        }
    }

    public static Flow scan(Path uiDir) throws IOException {
        List<String> screens = new ArrayList<>();
        List<Edge> edges = new ArrayList<>();
        try (Stream<Path> stream = Files.list(uiDir)) {
            for (Path file : stream.filter(p -> p.getFileName().toString().endsWith(".ui.json")).sorted().toList()) {
                String name = file.getFileName().toString().replace(".ui.json", "");
                screens.add(name);
                collect(UiParser.parse(Files.readString(file)).root, name, edges);
            }
        }
        return new Flow(screens, edges);
    }

    private static void collect(UiNode node, String screen, List<Edge> edges) {
        if (node.props.get("goto") instanceof String target)
            edges.add(new Edge(screen, target, node.id));
        if (node.rows != null)
            for (List<UiNode> row : node.rows)
                for (UiNode child : row) collect(child, screen, edges);
        if (node.children != null)
            for (UiNode child : node.children) collect(child, screen, edges);
    }

    private UiFlow() {}
}
