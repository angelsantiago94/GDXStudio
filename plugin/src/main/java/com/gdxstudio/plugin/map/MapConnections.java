package com.gdxstudio.plugin.map;

import org.w3c.dom.Element;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Conexiones entre mapas (Fase 2): destinos de puertas declarados en objetos. */
public final class MapConnections {
    public record Connection(String fromMap, String targetMap, int objectId) {}

    public record Report(List<String> maps, List<Connection> connections) {
        public List<String> broken() {
            List<String> broken = new ArrayList<>();
            for (Connection connection : connections)
                if (!maps.contains(connection.targetMap()))
                    broken.add(connection.fromMap() + " -> " + connection.targetMap());
            return broken;
        }
    }

    public static Report scan(Path mapsDir) throws IOException, Exception {
        List<String> maps = new ArrayList<>();
        List<Connection> connections = new ArrayList<>();
        try (Stream<Path> stream = Files.list(mapsDir)) {
            for (Path file : stream.filter(p -> p.getFileName().toString().endsWith(".tmx")).sorted().toList()) {
                String name = file.getFileName().toString().replace(".tmx", "");
                maps.add(name);
                TmxDocument doc = TmxDocument.load(file);
                for (Element group : doc.objectLayers())
                    for (Element object : TmxDocument.children(group, "object")) {
                        String type = TmxDocument.properties(object).get("type");
                        String target = TmxDocument.properties(object).get("targetMap");
                        if ("door".equals(type) && target != null)
                            connections.add(new Connection(name, target,
                                    Integer.parseInt(object.getAttribute("id"))));
                    }
            }
        }
        return new Report(maps, connections);
    }

    private MapConnections() {}
}
